package com.project.warehouse.stock.dto;

import jakarta.validation.constraints.NotNull;

public record MoveStockEntryLocationRequest(
        @NotNull Long locationId,
        String reason
) {}