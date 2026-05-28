package com.project.warehouse.alert.dto;

import com.project.warehouse.alert.domain.AlertType;
import java.time.LocalDateTime;

public record AlertResponse(
        Long id,
        Long productId,
        Long stockEntryId,
        String batchNo,
        AlertType alertType,
        Boolean acknowledged,
        String acknowledgedBy,
        LocalDateTime acknowledgedAt,
        LocalDateTime createdAt
) {}
