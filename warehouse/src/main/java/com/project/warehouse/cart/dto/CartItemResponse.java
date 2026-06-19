package com.project.warehouse.cart.dto;

import com.project.warehouse.catalog.product.domain.UnitType;

public record CartItemResponse(
        Long id,
        Long productId,
        String productName,
        String barcode,
        UnitType unit,
        Integer quantity
) {}
