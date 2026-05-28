package com.project.warehouse.location.infrastructure;

public interface LocationCapacityUsage {
    Long getLocationId();
    Long getUsedQuantity();
    Long getReservedQuantity();
}