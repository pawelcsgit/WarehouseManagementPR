package com.project.warehouse.stock.dto;

import com.project.warehouse.stock.domain.MovementType;
import java.time.LocalDateTime;

public record StockMovementResponse(
        Long id,
        Long productId,
        Long stockEntryId,
        MovementType movementType,
        Integer quantity,
        LocalDateTime movedAt,
        String reason,
        String operationId
) {}
