package com.project.warehouse.quality.dto;

import com.project.warehouse.returns.domain.CustomerReturnQuality;
import com.project.warehouse.quality.domain.QualityInspectionStatus;

import java.time.LocalDateTime;

public record QualityInspectionResponse(
        Long id,
        QualityInspectionStatus status,
        Long customerReturnId,
        String returnNo,
        Long stockEntryId,
        String batchNo,
        Long productId,
        String productName,
        Integer quantity,
        CustomerReturnQuality returnQuality,
        String notes,
        LocalDateTime decisionAt,
        String decisionBy,
        LocalDateTime createdAt
) {}