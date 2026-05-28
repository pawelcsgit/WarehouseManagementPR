package com.project.warehouse.quality.application;

import com.project.warehouse.admin.time.application.TimeService;
import com.project.warehouse.quality.dto.QualityInspectionDecisionRequest;
import com.project.warehouse.quality.dto.QualityInspectionResponse;
import com.project.warehouse.shared.exception.ConflictException;
import com.project.warehouse.shared.exception.ResourceNotFoundException;
import com.project.warehouse.stock.domain.BatchStatus;
import com.project.warehouse.returns.domain.CustomerReturn;
import com.project.warehouse.stock.domain.MovementType;
import com.project.warehouse.quality.domain.QualityInspection;
import com.project.warehouse.quality.domain.QualityInspectionStatus;
import com.project.warehouse.stock.domain.StockEntry;
import com.project.warehouse.stock.domain.StockMovement;
import com.project.warehouse.returns.infrastructure.CustomerReturnRepository;
import com.project.warehouse.quality.infrastructure.QualityInspectionRepository;
import com.project.warehouse.stock.infrastructure.StockMovementRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@Transactional(readOnly = true)
public class QualityInspectionService {

    private final QualityInspectionRepository qualityInspectionRepository;
    private final CustomerReturnRepository customerReturnRepository;
    private final StockMovementRepository stockMovementRepository;
    private final TimeService timeService;

    public QualityInspectionService(QualityInspectionRepository qualityInspectionRepository,
                                    CustomerReturnRepository customerReturnRepository,
                                    StockMovementRepository stockMovementRepository,
                                    TimeService timeService) {
        this.qualityInspectionRepository = qualityInspectionRepository;
        this.customerReturnRepository = customerReturnRepository;
        this.stockMovementRepository = stockMovementRepository;
        this.timeService = timeService;
    }

    public Page<QualityInspectionResponse> getAll(QualityInspectionStatus status, Pageable pageable) {
        Page<QualityInspection> inspections = status == null
                ? qualityInspectionRepository.findAll(pageable)
                : qualityInspectionRepository.findByStatus(status, pageable);
        return inspections.map(this::toResponse);
    }

    public QualityInspectionResponse getById(Long id) {
        return toResponse(findInspection(id));
    }

    @Transactional
    public QualityInspectionResponse createForReturn(Long returnId) {
        CustomerReturn customerReturn = customerReturnRepository.findById(returnId)
                .orElseThrow(() -> new ResourceNotFoundException("Return not found: " + returnId));
        return toResponse(createPendingInspection(customerReturn));
    }

    @Transactional
    public QualityInspection createPendingInspection(CustomerReturn customerReturn) {
        if (customerReturn.getStockEntry() == null) {
            throw new ConflictException("Return has no stock entry for quality inspection: " + customerReturn.getId());
        }
        return qualityInspectionRepository.findByCustomerReturnId(customerReturn.getId())
                .orElseGet(() -> {
                    QualityInspection inspection = new QualityInspection();
                    inspection.setCustomerReturn(customerReturn);
                    inspection.setStockEntry(customerReturn.getStockEntry());
                    inspection.setStatus(QualityInspectionStatus.PENDING);
                    return qualityInspectionRepository.save(inspection);
                });
    }

    @Transactional
    public QualityInspectionResponse approve(Long id, QualityInspectionDecisionRequest request) {
        QualityInspection inspection = findPendingInspection(id);
        StockEntry entry = inspection.getStockEntry();
        entry.setStatus(BatchStatus.ACTIVE);
        applyDecision(inspection, QualityInspectionStatus.APPROVED, request);
        return toResponse(inspection);
    }

    @Transactional
    public QualityInspectionResponse reject(Long id, QualityInspectionDecisionRequest request) {
        QualityInspection inspection = findPendingInspection(id);
        inspection.getStockEntry().setStatus(BatchStatus.BLOCKED);
        applyDecision(inspection, QualityInspectionStatus.REJECTED, request);
        return toResponse(inspection);
    }

    @Transactional
    public QualityInspectionResponse dispose(Long id, QualityInspectionDecisionRequest request) {
        QualityInspection inspection = findPendingInspection(id);
        StockEntry entry = inspection.getStockEntry();
        int current = entry.getQuantityCurrent() == null ? 0 : entry.getQuantityCurrent();
        int reserved = entry.getQuantityReserved() == null ? 0 : entry.getQuantityReserved();
        if (reserved > 0) {
            throw new ConflictException("Cannot dispose reserved returned stock entry: " + entry.getId());
        }

        entry.setQuantityCurrent(0);
        entry.setQuantityReserved(0);
        entry.setStatus(BatchStatus.DISPOSED);

        if (current > 0) {
            StockMovement movement = new StockMovement();
            movement.setProduct(entry.getProduct());
            movement.setStockEntry(entry);
            movement.setMovementType(MovementType.DISPOSAL);
            movement.setQuantity(current);
            movement.setReason("QUALITY_DISPOSAL:" + inspection.getCustomerReturn().getReturnNo());
            movement.setOperationId(UUID.randomUUID().toString());
            movement.setMovedAt(timeService.nowDateTime());
            stockMovementRepository.save(movement);
        }

        applyDecision(inspection, QualityInspectionStatus.DISPOSED, request);
        return toResponse(inspection);
    }

    private QualityInspection findInspection(Long id) {
        return qualityInspectionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Quality inspection not found: " + id));
    }

    private QualityInspection findPendingInspection(Long id) {
        QualityInspection inspection = findInspection(id);
        if (inspection.getStatus() != QualityInspectionStatus.PENDING) {
            throw new ConflictException("Quality inspection is already decided: " + id);
        }
        return inspection;
    }

    private void applyDecision(QualityInspection inspection,
                               QualityInspectionStatus status,
                               QualityInspectionDecisionRequest request) {
        inspection.setStatus(status);
        inspection.setNotes(request == null ? null : request.notes());
        inspection.setDecisionBy(request == null ? null : request.decisionBy());
        inspection.setDecisionAt(timeService.nowDateTime());
    }

    private QualityInspectionResponse toResponse(QualityInspection inspection) {
        CustomerReturn customerReturn = inspection.getCustomerReturn();
        StockEntry stockEntry = inspection.getStockEntry();
        return new QualityInspectionResponse(
                inspection.getId(),
                inspection.getStatus(),
                customerReturn.getId(),
                customerReturn.getReturnNo(),
                stockEntry.getId(),
                stockEntry.getBatchNo(),
                customerReturn.getProduct().getId(),
                customerReturn.getProduct().getName(),
                customerReturn.getQuantity(),
                customerReturn.getQuality(),
                inspection.getNotes(),
                inspection.getDecisionAt(),
                inspection.getDecisionBy(),
                inspection.getCreatedAt()
        );
    }
}