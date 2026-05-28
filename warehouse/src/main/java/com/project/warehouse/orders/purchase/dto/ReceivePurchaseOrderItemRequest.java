package com.project.warehouse.orders.purchase.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;

public record ReceivePurchaseOrderItemRequest(
        @NotNull @Positive Integer quantity,
        @Size(max = 64) String batchNo,
        @NotNull LocalDate expiryDate,
        LocalDate receivedDate,
        @NotNull @DecimalMin(value = "0.0", inclusive = true) BigDecimal purchasePrice
) {}