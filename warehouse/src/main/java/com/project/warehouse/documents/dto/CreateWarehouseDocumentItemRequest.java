package com.project.warehouse.documents.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;

public record CreateWarehouseDocumentItemRequest(
        Long productId,
        @Size(max = 64) String barcode,
        Long stockEntryId,
        @Size(max = 64) String batchNo,
        @NotNull @Positive Integer quantity,
        LocalDate expiryDate,
        @DecimalMin(value = "0.0", inclusive = true) BigDecimal purchasePrice,
        Long sourceLocationId,
        Long targetLocationId
) {}