package com.project.warehouse.shared.idempotency.application;

import com.project.warehouse.admin.time.application.TimeService;
import com.project.warehouse.shared.exception.BadRequestException;
import com.project.warehouse.shared.exception.ConflictException;
import com.project.warehouse.shared.idempotency.domain.IdempotencyRecord;
import com.project.warehouse.shared.idempotency.infrastructure.IdempotencyRecordRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.function.Supplier;

@Service
public class IdempotencyService {

    private final IdempotencyRecordRepository idempotencyRecordRepository;
    private final ObjectMapper objectMapper;
    private final TimeService timeService;
    private final long ttlHours;

    public IdempotencyService(IdempotencyRecordRepository idempotencyRecordRepository,
                              ObjectMapper objectMapper,
                              TimeService timeService,
                              @Value("${warehouse.idempotency.ttl-hours:24}") long ttlHours) {
        this.idempotencyRecordRepository = idempotencyRecordRepository;
        this.objectMapper = objectMapper;
        this.timeService = timeService;
        this.ttlHours = Math.max(1, ttlHours);
    }

    @Transactional
    public <T> T executeRequired(String operationType,
                                 String idempotencyKey,
                                 Object requestPayload,
                                 Class<T> responseType,
                                 Supplier<T> operation) {
        String normalizedKey = normalizeIdempotencyKey(idempotencyKey);
        String requestHash = hashPayload(requestPayload);

        IdempotencyRecord record = findOrCreateRecord(normalizedKey, operationType, requestHash);
        validateRecord(record, operationType, requestHash);

        if (IdempotencyRecord.STATUS_COMPLETED.equals(record.getStatus())) {
            return deserialize(record.getResponseJson(), responseType);
        }

        T response = operation.get();
        record.setResponseJson(serialize(response));
        record.setStatus(IdempotencyRecord.STATUS_COMPLETED);
        return response;
    }

    public String hashBytes(byte[] bytes) {
        return sha256(bytes);
    }

    @Scheduled(fixedDelayString = "${warehouse.idempotency.cleanup-interval-ms:3600000}")
    @Transactional
    public void deleteExpiredRecords() {
        idempotencyRecordRepository.deleteByExpiresAtBefore(timeService.nowDateTime());
    }

    private IdempotencyRecord findOrCreateRecord(String idempotencyKey, String operationType, String requestHash) {
        return idempotencyRecordRepository.findByIdempotencyKey(idempotencyKey)
                .orElseGet(() -> createRecord(idempotencyKey, operationType, requestHash));
    }

    private IdempotencyRecord createRecord(String idempotencyKey, String operationType, String requestHash) {
        IdempotencyRecord record = new IdempotencyRecord();
        record.setIdempotencyKey(idempotencyKey);
        record.setOperationType(operationType);
        record.setRequestHash(requestHash);
        record.setStatus(IdempotencyRecord.STATUS_PROCESSING);
        record.setExpiresAt(timeService.nowDateTime().plusHours(ttlHours));

        try {
            return idempotencyRecordRepository.saveAndFlush(record);
        } catch (DataIntegrityViolationException ex) {
            throw new ConflictException("Idempotency key is already being processed: " + idempotencyKey);
        }
    }

    private void validateRecord(IdempotencyRecord record, String operationType, String requestHash) {
        if (!record.getOperationType().equals(operationType)) {
            throw new ConflictException("Idempotency-Key was already used for a different operation");
        }
        if (!record.getRequestHash().equals(requestHash)) {
            throw new ConflictException("Idempotency-Key was already used for a different request");
        }
        if (!IdempotencyRecord.STATUS_COMPLETED.equals(record.getStatus())
                && !IdempotencyRecord.STATUS_PROCESSING.equals(record.getStatus())) {
            throw new ConflictException("Invalid idempotency record status: " + record.getStatus());
        }
    }

    private String normalizeIdempotencyKey(String idempotencyKey) {
        if (idempotencyKey == null || idempotencyKey.isBlank()) {
            throw new BadRequestException("Idempotency-Key header is required");
        }

        String normalized = idempotencyKey.trim();
        if (normalized.length() > 100) {
            throw new BadRequestException("Idempotency-Key must not exceed 100 characters");
        }
        return normalized;
    }

    private String hashPayload(Object requestPayload) {
        return sha256(serialize(requestPayload).getBytes(StandardCharsets.UTF_8));
    }

    private String sha256(byte[] bytes) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(bytes));
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 algorithm is not available", ex);
        }
    }

    private String serialize(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (RuntimeException ex) {
            throw new IllegalStateException("Could not serialize idempotency payload", ex);
        }
    }

    private <T> T deserialize(String json, Class<T> responseType) {
        if (json == null || json.isBlank()) {
            throw new ConflictException("Idempotency record is completed without stored response");
        }
        try {
            return objectMapper.readValue(json, responseType);
        } catch (RuntimeException ex) {
            throw new IllegalStateException("Could not deserialize idempotency response", ex);
        }
    }
}
