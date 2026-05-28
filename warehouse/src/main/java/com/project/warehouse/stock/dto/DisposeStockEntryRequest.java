package com.project.warehouse.stock.dto;

import jakarta.validation.constraints.Size;

public record DisposeStockEntryRequest(
        @Size(max = 255) String reason
) {}
