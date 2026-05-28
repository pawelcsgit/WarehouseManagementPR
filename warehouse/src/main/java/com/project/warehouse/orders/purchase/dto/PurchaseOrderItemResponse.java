package com.project.warehouse.orders.purchase.dto;

import java.math.BigDecimal;

public record PurchaseOrderItemResponse(
        Long id,
        Long productId,
        String productName,
        Integer orderedQuantity,
        Integer receivedQuantity,
        BigDecimal unitPrice
) {}