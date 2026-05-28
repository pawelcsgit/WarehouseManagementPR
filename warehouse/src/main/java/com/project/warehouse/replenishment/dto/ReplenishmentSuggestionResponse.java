package com.project.warehouse.replenishment.dto;

import java.math.BigDecimal;

public record ReplenishmentSuggestionResponse(
        Long productId,
        String productName,
        String barcode,
        String categoryCode,
        String categoryName,
        Integer minStockLevel,
        Integer quantityCurrent,
        Integer quantityReserved,
        Integer quantityAvailable,
        Integer suggestedQuantity,
        Long suggestedSupplierId,
        String suggestedSupplierName,
        BigDecimal lastPurchasePrice
) {}