package com.project.warehouse.location.infrastructure;

public interface LocationCapacityUsage {
    Long getLocationId();
    Long getUsedQuantity();
    Long getReservedQuantity();
    Long getUsedAreaCm2();
    Long getReservedAreaCm2();
}
