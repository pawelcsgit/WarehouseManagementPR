package com.project.warehouse.delivery.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;

public record CreateDeliveryItemRequest(
        @NotBlank @Size(max = 200) String productName,
        @Pattern(regexp = "\\d{13}", message = "Barcode must be a 13-digit EAN-13 code") String barcode,
        @NotBlank @Size(max = 64) String batchNo,
        @NotNull @Positive Integer quantity,
        LocalDate expiryDate,
        @DecimalMin(value = "0.0", inclusive = true) BigDecimal purchasePrice
) {}
