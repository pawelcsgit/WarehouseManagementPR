package com.project.warehouse.location.dto;

import java.util.List;

public record WarehouseTopologyNodeResponse(
        String nodeType,
        String key,
        String label,
        Integer capacityQuantity,
        Integer usedQuantity,
        Integer reservedQuantity,
        Integer availableQuantity,
        Integer capacityAreaCm2,
        Integer usedAreaCm2,
        Integer reservedAreaCm2,
        Integer availableAreaCm2,
        Double occupancyPercent,
        WarehouseLocationResponse location,
        List<WarehouseTopologyNodeResponse> children
) {}
