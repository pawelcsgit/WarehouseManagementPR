package com.project.warehouse.disposal.application;

import com.project.warehouse.admin.time.application.TimeService;
import com.project.warehouse.disposal.domain.Disposal;
import com.project.warehouse.disposal.domain.DisposalReason;
import com.project.warehouse.disposal.domain.DisposalStatus;
import com.project.warehouse.disposal.dto.CreateDisposalRequest;
import com.project.warehouse.disposal.dto.DisposalDecisionRequest;
import com.project.warehouse.disposal.dto.DisposalResponse;
import com.project.warehouse.disposal.infrastructure.DisposalRepository;
import com.project.warehouse.shared.exception.BadRequestException;
import com.project.warehouse.shared.exception.ConflictException;
import com.project.warehouse.shared.exception.ResourceNotFoundException;
import com.project.warehouse.stock.domain.BatchStatus;
import com.project.warehouse.stock.domain.MovementType;
import com.project.warehouse.stock.domain.StockEntry;
import com.project.warehouse.stock.domain.StockMovement;
import com.project.warehouse.stock.infrastructure.StockEntryRepository;
import com.project.warehouse.stock.infrastructure.StockMovementRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.UUID;

@Service
@Transactional(readOnly = true)
public class DisposalService {

    private static final DateTimeFormatter DISPOSAL_NO_FORMAT = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");
    private static final List<DisposalStatus> ACTIVE_DISPOSAL_STATUSES = List.of(DisposalStatus.PENDING, DisposalStatus.EXECUTED);

    private final DisposalRepository disposalRepository;
    private final StockEntryRepository stockEntryRepository;
    private final StockMovementRepository stockMovementRepository;
    private final TimeService timeService;

    public DisposalService(DisposalRepository disposalRepository,
                           StockEntryRepository stockEntryRepository,
                           StockMovementRepository stockMovementRepository,
                           TimeService timeService) {
        this.disposalRepository = disposalRepository;
        this.stockEntryRepository = stockEntryRepository;
        this.stockMovementRepository = stockMovementRepository;
        this.timeService = timeService;
    }

    public Page<DisposalResponse> getAll(DisposalStatus status, Pageable pageable) {
        return disposalRepository.findByStatusWithDetails(status, pageable).map(this::toResponse);
    }

    public DisposalResponse getById(Long id) {
        return toResponse(findDisposal(id));
    }

    @Transactional
    public DisposalResponse create(CreateDisposalRequest request) {
        StockEntry entry = stockEntryRepository.findById(request.stockEntryId())
                .orElseThrow(() -> new ResourceNotFoundException("Stock entry not found: " + request.stockEntryId()));
        Disposal disposal = createPendingDisposal(entry, request.reason() == null ? DisposalReason.OTHER : request.reason(), "MANUAL", request.notes());
        return toResponse(disposal);
    }

    @Transactional
    public int createPendingForExpiredEntries(String source) {
        LocalDate today = timeService.nowDate();
        List<StockEntry> entries = stockEntryRepository.findExpiredEntriesForDisposal(today);
        int created = 0;
        for (StockEntry entry : entries) {
            if (disposalRepository.existsByStockEntryIdAndStatusIn(entry.getId(), ACTIVE_DISPOSAL_STATUSES)) {
                entry.setStatus(BatchStatus.EXPIRED);
                continue;
            }
            createPendingDisposal(entry, DisposalReason.EXPIRED, source, "Auto-created for expired batch");
            created++;
        }
        return created;
    }

    @Transactional
    public DisposalResponse execute(Long id, DisposalDecisionRequest request) {
        Disposal disposal = findPendingDisposal(id);
        StockEntry entry = disposal.getStockEntry();
        int current = entry.getQuantityCurrent() == null ? 0 : entry.getQuantityCurrent();
        int reserved = entry.getQuantityReserved() == null ? 0 : entry.getQuantityReserved();

        if (current <= 0) {
            throw new BadRequestException("Stock entry has no quantity to dispose: " + entry.getId());
        }
        if (reserved > 0) {
            throw new ConflictException("Cannot execute disposal for reserved stock entry: " + entry.getId());
        }

        entry.setQuantityCurrent(0);
        entry.setQuantityReserved(0);
        entry.setStatus(BatchStatus.DISPOSED);

        StockMovement movement = new StockMovement();
        movement.setProduct(entry.getProduct());
        movement.setStockEntry(entry);
        movement.setMovementType(MovementType.DISPOSAL);
        movement.setQuantity(current);
        movement.setReason("DISPOSAL:" + disposal.getDisposalNo() + ":" + disposal.getReason());
        movement.setOperationId(UUID.randomUUID().toString());
        movement.setMovedAt(timeService.nowDateTime());
        stockMovementRepository.save(movement);

        disposal.setQuantity(current);
        disposal.setStatus(DisposalStatus.EXECUTED);
        disposal.setExecutedAt(timeService.nowDateTime());
        disposal.setExecutedBy(blankToNull(request == null ? null : request.decidedBy()));
        if (blankToNull(request == null ? null : request.notes()) != null) {
            disposal.setNotes(request.notes().trim());
        }
        return toResponse(disposal);
    }

    @Transactional
    public DisposalResponse cancel(Long id, DisposalDecisionRequest request) {
        Disposal disposal = findPendingDisposal(id);
        disposal.setStatus(DisposalStatus.CANCELLED);
        disposal.setCancelledAt(timeService.nowDateTime());
        disposal.setCancelledBy(blankToNull(request == null ? null : request.decidedBy()));
        if (blankToNull(request == null ? null : request.notes()) != null) {
            disposal.setNotes(request.notes().trim());
        }
        return toResponse(disposal);
    }

    private Disposal createPendingDisposal(StockEntry entry, DisposalReason reason, String source, String notes) {
        validateEntryCanBeDisposed(entry);
        return disposalRepository.findByStockEntryIdAndStatusIn(entry.getId(), ACTIVE_DISPOSAL_STATUSES)
                .orElseGet(() -> {
                    entry.setStatus(BatchStatus.EXPIRED);
                    Disposal disposal = new Disposal();
                    disposal.setDisposalNo(generateDisposalNo());
                    disposal.setStockEntry(entry);
                    disposal.setProduct(entry.getProduct());
                    disposal.setQuantity(entry.getQuantityCurrent());
                    disposal.setReason(reason);
                    disposal.setStatus(DisposalStatus.PENDING);
                    disposal.setSource(source);
                    disposal.setNotes(blankToNull(notes));
                    return disposalRepository.save(disposal);
                });
    }

    private void validateEntryCanBeDisposed(StockEntry entry) {
        if (entry.getStatus() == BatchStatus.DISPOSED) {
            throw new ConflictException("Stock entry is already disposed: " + entry.getId());
        }
        int current = entry.getQuantityCurrent() == null ? 0 : entry.getQuantityCurrent();
        if (current <= 0) {
            throw new BadRequestException("Stock entry has no quantity to dispose: " + entry.getId());
        }
    }

    private Disposal findDisposal(Long id) {
        return disposalRepository.findByIdWithDetails(id)
                .orElseThrow(() -> new ResourceNotFoundException("Disposal not found: " + id));
    }

    private Disposal findPendingDisposal(Long id) {
        Disposal disposal = findDisposal(id);
        if (disposal.getStatus() != DisposalStatus.PENDING) {
            throw new ConflictException("Only PENDING disposal can be processed: " + id);
        }
        return disposal;
    }

    private String generateDisposalNo() {
        String base = "DIS-" + timeService.nowDateTime().format(DISPOSAL_NO_FORMAT);
        String candidate = base;
        int suffix = 1;
        while (disposalRepository.existsByDisposalNo(candidate)) {
            candidate = base + "-" + suffix;
            suffix++;
        }
        return candidate;
    }

    private DisposalResponse toResponse(Disposal disposal) {
        StockEntry entry = disposal.getStockEntry();
        return new DisposalResponse(
                disposal.getId(),
                disposal.getDisposalNo(),
                disposal.getStatus(),
                disposal.getReason(),
                entry.getId(),
                entry.getBatchNo(),
                disposal.getProduct().getId(),
                disposal.getProduct().getName(),
                disposal.getQuantity(),
                entry.getExpiryDate(),
                disposal.getSource(),
                disposal.getNotes(),
                disposal.getExecutedAt(),
                disposal.getExecutedBy(),
                disposal.getCancelledAt(),
                disposal.getCancelledBy(),
                disposal.getCreatedAt()
        );
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}