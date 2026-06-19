package com.project.warehouse.location.dto;

import com.project.warehouse.location.domain.WarehouseLocationType;

import java.time.LocalDateTime;

public record WarehouseLocationResponse(
        Long id,
        String code,
        String name,
        String zone,
        Boolean active,
        WarehouseLocationType type,
        String aisle,
        String rack,
        String shelf,
        String bin,
        Integer widthCm,
        Integer lengthCm,
        Integer capacityAreaCm2,
        Integer capacityQuantity,
        Integer usedQuantity,
        Integer reservedQuantity,
        Integer availableQuantity,
        Integer usedAreaCm2,
        Integer reservedAreaCm2,
        Integer availableAreaCm2,
        Double occupancyPercent,
        Boolean blocked,
        String blockedReason,
        LocalDateTime createdAt
) {}
