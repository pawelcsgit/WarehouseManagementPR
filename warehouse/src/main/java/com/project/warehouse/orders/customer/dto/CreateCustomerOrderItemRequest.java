package com.project.warehouse.orders.customer.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record CreateCustomerOrderItemRequest(
        @NotNull Long productId,
        @NotNull @Positive Integer quantity
) {}
