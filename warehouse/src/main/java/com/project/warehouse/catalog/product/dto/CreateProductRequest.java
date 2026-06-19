package com.project.warehouse.catalog.product.dto;

import com.project.warehouse.catalog.product.domain.UnitType;
import jakarta.validation.constraints.*;

public record CreateProductRequest(
        @NotBlank @Size(max = 200) String name,
        @NotNull Long categoryId,
        @NotNull UnitType unit,
        @NotBlank @Pattern(regexp = "\\d{13}", message = "Barcode must be a 13-digit EAN-13 code") String barcode,
        @NotNull @Min(0) Integer minStockLevel,
        @NotNull Boolean active,
        Long defaultLocationId,
        @Positive Integer itemWidthCm,
        @Positive Integer itemLengthCm
) {}
