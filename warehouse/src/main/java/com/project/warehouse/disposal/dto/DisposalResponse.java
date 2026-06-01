package com.project.warehouse.disposal.dto;

import com.project.warehouse.disposal.domain.DisposalReason;
import com.project.warehouse.disposal.domain.DisposalStatus;

import java.time.LocalDate;
import java.time.LocalDateTime;

public record DisposalResponse(
        Long id,
        String disposalNo,
        DisposalStatus status,
        DisposalReason reason,
        Long stockEntryId,
        String batchNo,
        Long productId,
        String productName,
        Integer quantity,
        LocalDate expiryDate,
        String source,
        String notes,
        LocalDateTime executedAt,
        String executedBy,
        LocalDateTime cancelledAt,
        String cancelledBy,
        LocalDateTime createdAt
) {}