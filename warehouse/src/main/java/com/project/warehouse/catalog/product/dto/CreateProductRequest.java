package com.project.warehouse.catalog.product.dto;

import com.project.warehouse.catalog.product.domain.UnitType;
import jakarta.validation.constraints.*;

public record CreateProductRequest(
        @NotBlank @Size(max = 200) String name,
        @NotNull Long categoryId,
        @NotNull UnitType unit,
        @NotBlank @Size(max = 64) String barcode,
        @NotNull @Min(0) Integer minStockLevel,
        @NotNull Boolean active
) {}
