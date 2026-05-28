package com.project.warehouse.stock.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record IssueStockByBatchRequest(
        @NotBlank @Size(max = 64) String barcode,
        @NotBlank @Size(max = 64) String batchNo,
        @NotNull @Positive Integer quantity,
        @Size(max = 255) String reason
) {}