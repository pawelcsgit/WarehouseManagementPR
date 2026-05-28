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
        Integer capacityQuantity,
        Integer usedQuantity,
        Integer reservedQuantity,
        Integer availableQuantity,
        Double occupancyPercent,
        Boolean blocked,
        String blockedReason,
        LocalDateTime createdAt
) {}