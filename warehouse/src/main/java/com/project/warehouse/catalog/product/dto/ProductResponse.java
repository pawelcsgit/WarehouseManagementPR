package com.project.warehouse.catalog.product.dto;

import com.project.warehouse.catalog.product.domain.UnitType;
import java.time.LocalDateTime;

public record ProductResponse(
        Long id,
        String name,
        Long categoryId,
        String categoryName,
        UnitType unit,
        String barcode,
        Integer minStockLevel,
        Integer quantityCurrent,
        Integer quantityReserved,
        Integer quantityAvailable,
        Boolean active,
        LocalDateTime createdAt
) {}
