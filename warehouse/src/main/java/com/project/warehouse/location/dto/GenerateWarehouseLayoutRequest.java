package com.project.warehouse.location.dto;

import com.project.warehouse.location.domain.WarehouseLocationType;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

public record GenerateWarehouseLayoutRequest(
        @NotBlank @Size(max = 20) String codePrefix,
        @Size(max = 80) String zone,
        @Size(max = 150) String namePrefix,
        WarehouseLocationType type,
        @NotNull @Min(1) @Max(50) Integer aisleCount,
        @NotNull @Min(1) @Max(100) Integer racksPerAisle,
        @NotNull @Min(1) @Max(50) Integer shelvesPerRack,
        @NotNull @Min(1) @Max(50) Integer binsPerShelf,
        @PositiveOrZero Integer capacityQuantity,
        @Positive Integer widthCm,
        @Positive Integer lengthCm,
        Boolean active
) {}
