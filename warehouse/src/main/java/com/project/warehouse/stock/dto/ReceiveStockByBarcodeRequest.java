package com.project.warehouse.stock.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;

public record ReceiveStockByBarcodeRequest(
        @NotBlank @Size(max = 64) String barcode,
        @Size(max = 64) String batchNo,
        @NotNull @Positive Integer quantity,
        @NotNull LocalDate expiryDate,
        LocalDate receivedDate,
        @Size(max = 150) String supplier,
        @NotNull @DecimalMin(value = "0.0", inclusive = true) BigDecimal purchasePrice
) {}
