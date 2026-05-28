package com.project.warehouse.location.dto;

public record GenerateWarehouseLayoutResponse(
        String codePrefix,
        String zone,
        Integer requestedLocations,
        Integer createdLocations,
        Integer skippedExisting
) {}