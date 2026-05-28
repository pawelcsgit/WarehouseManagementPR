package com.project.warehouse.orders.purchase.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;

public record CreatePurchaseOrderItemRequest(
        @NotNull Long productId,
        @NotNull @Positive Integer quantity,
        @DecimalMin(value = "0.0", inclusive = true) BigDecimal unitPrice
) {}