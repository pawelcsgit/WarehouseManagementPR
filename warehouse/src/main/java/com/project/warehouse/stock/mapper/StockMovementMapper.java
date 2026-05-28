package com.project.warehouse.stock.mapper;

import com.project.warehouse.stock.dto.StockMovementResponse;
import com.project.warehouse.stock.domain.StockMovement;

public final class StockMovementMapper {

    private StockMovementMapper() {
    }

    public static StockMovementResponse toResponse(StockMovement movement) {
        Long productId = movement.getProduct() != null ? movement.getProduct().getId() : null;
        Long stockEntryId = movement.getStockEntry() != null ? movement.getStockEntry().getId() : null;

        return new StockMovementResponse(
                movement.getId(),
                productId,
                stockEntryId,
                movement.getMovementType(),
                movement.getQuantity(),
                movement.getMovedAt(),
                movement.getReason(),
                movement.getOperationId()
        );
    }
}
