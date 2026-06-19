package com.project.warehouse.location.dto;

import com.project.warehouse.location.domain.WarehouseLocationType;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.NotBlank;

public record CreateWarehouseLocationRequest(
        @NotBlank @Size(max = 64) String code,
        @NotBlank @Size(max = 150) String name,
        @Size(max = 80) String zone,
        Boolean active,
        WarehouseLocationType type,
        @Size(max = 30) String aisle,
        @Size(max = 30) String rack,
        @Size(max = 30) String shelf,
        @Size(max = 30) String bin,
        @PositiveOrZero Integer capacityQuantity,
        @Positive Integer widthCm,
        @Positive Integer lengthCm,
        Boolean blocked,
        @Size(max = 255) String blockedReason
) {}
