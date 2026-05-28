package com.project.warehouse.alert.application;

import com.project.warehouse.alert.dto.AlertResponse;
import com.project.warehouse.alert.dto.AlertAcknowledgementHistoryResponse;
import com.project.warehouse.shared.exception.BadRequestException;
import com.project.warehouse.shared.exception.ResourceNotFoundException;
import com.project.warehouse.alert.mapper.AlertMapper;
import com.project.warehouse.alert.domain.Alert;
import com.project.warehouse.alert.domain.AlertAcknowledgementHistory;
import com.project.warehouse.alert.domain.AlertType;
import com.project.warehouse.alert.infrastructure.AlertAcknowledgementHistoryRepository;
import com.project.warehouse.alert.infrastructure.AlertRepository;
import com.project.warehouse.admin.time.application.TimeService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class AlertService {

    private final AlertRepository alertRepository;
    private final AlertAcknowledgementHistoryRepository acknowledgementHistoryRepository;
    private final TimeService timeService;

    public AlertService(AlertRepository alertRepository,
                        AlertAcknowledgementHistoryRepository acknowledgementHistoryRepository,
                        TimeService timeService) {
        this.alertRepository = alertRepository;
        this.acknowledgementHistoryRepository = acknowledgementHistoryRepository;
        this.timeService = timeService;
    }

    @Transactional(readOnly = true)
    public List<AlertResponse> getActiveAlerts() {
        return alertRepository.findByAcknowledgedFalseOrderByCreatedAtDesc().stream()
                .sorted(Comparator
                        .comparing((Alert a) -> a.getAlertType() == AlertType.EXPIRED ? 0 : 1)
                        .thenComparing(a -> a.getStockEntry() != null ? a.getStockEntry().getExpiryDate() : LocalDate.MAX))
                .map(AlertMapper::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public Page<AlertResponse> getActiveAlerts(Pageable pageable) {
        return alertRepository.findActiveAlerts(AlertType.EXPIRED, pageable)
                .map(AlertMapper::toResponse);
    }

    @Transactional(readOnly = true)
    public List<AlertResponse> getActiveAlertsByType(AlertType type) {
        return alertRepository.findByAlertTypeAndAcknowledgedFalseOrderByCreatedAtDesc(type).stream()
                .map(AlertMapper::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public Page<AlertResponse> getActiveAlertsByType(AlertType type, Pageable pageable) {
        return alertRepository.findByAlertTypeAndAcknowledgedFalseOrderByCreatedAtDesc(type, pageable)
                .map(AlertMapper::toResponse);
    }

    @Transactional(readOnly = true)
    public Map<AlertType, Long> getAlertCountByType() {
        return alertRepository.findByAcknowledgedFalseOrderByCreatedAtDesc().stream()
                .collect(Collectors.groupingBy(Alert::getAlertType, Collectors.counting()));
    }

    @Transactional(readOnly = true)
    public List<AlertAcknowledgementHistoryResponse> getAcknowledgementHistory(Long alertId) {
        if (!alertRepository.existsById(alertId)) {
            throw new ResourceNotFoundException("Alert nie istnieje: " + alertId);
        }

        return acknowledgementHistoryRepository.findByAlertIdOrderByAcknowledgedAtDesc(alertId).stream()
                .map(this::toAcknowledgementHistoryResponse)
                .toList();
    }

    @Transactional
    public AlertResponse acknowledgeAlert(Long alertId, String acknowledgedBy) {
        Alert alert = alertRepository.findById(alertId)
                .orElseThrow(() -> new ResourceNotFoundException("Alert nie istnieje: " + alertId));

        if (Boolean.TRUE.equals(alert.getAcknowledged())) {
            throw new BadRequestException("Alert " + alertId + " jest juz potwierdzony");
        }

        alert.setAcknowledged(true);
        alert.setAcknowledgedBy(acknowledgedBy);
        alert.setAcknowledgedAt(timeService.nowDateTime());

        AlertAcknowledgementHistory history = new AlertAcknowledgementHistory();
        history.setAlert(alert);
        history.setAcknowledgedBy(acknowledgedBy);
        history.setAcknowledgedAt(alert.getAcknowledgedAt());
        acknowledgementHistoryRepository.save(history);

        return AlertMapper.toResponse(alert);
    }

    private AlertAcknowledgementHistoryResponse toAcknowledgementHistoryResponse(AlertAcknowledgementHistory history) {
        return new AlertAcknowledgementHistoryResponse(
                history.getId(),
                history.getAlert().getId(),
                history.getAcknowledgedBy(),
                history.getAcknowledgedAt(),
                history.getCreatedBy()
        );
    }

}
