package com.project.warehouse.orders.customer.dto;

public record CustomerOrderItemResponse(
        Long id,
        Long productId,
        String productName,
        Integer requestedQuantity,
        Integer reservedQuantity,
        Integer issuedQuantity
) {}
