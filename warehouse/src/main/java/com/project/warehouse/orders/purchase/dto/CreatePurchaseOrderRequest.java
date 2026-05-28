package com.project.warehouse.orders.purchase.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;
import java.util.List;

public record CreatePurchaseOrderRequest(
        @NotNull Long supplierId,
        LocalDate expectedDate,
        @NotEmpty List<@Valid CreatePurchaseOrderItemRequest> items
) {}