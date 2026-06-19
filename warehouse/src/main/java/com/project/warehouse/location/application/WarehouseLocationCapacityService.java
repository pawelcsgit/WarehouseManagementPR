package com.project.warehouse.location.application;

import com.project.warehouse.shared.exception.ConflictException;
import com.project.warehouse.stock.domain.StockEntry;
import com.project.warehouse.location.domain.WarehouseLocation;
import com.project.warehouse.stock.infrastructure.StockEntryRepository;
import com.project.warehouse.location.infrastructure.LocationCapacityUsage;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@Transactional(readOnly = true)
public class WarehouseLocationCapacityService {

    private final StockEntryRepository stockEntryRepository;

    public WarehouseLocationCapacityService(StockEntryRepository stockEntryRepository) {
        this.stockEntryRepository = stockEntryRepository;
    }

    public Map<Long, CapacityMetrics> getCapacityMetricsByLocation() {
        List<LocationCapacityUsage> usageRows = stockEntryRepository.findLocationCapacityUsage();
        Map<Long, CapacityMetrics> result = new HashMap<>();
        for (LocationCapacityUsage row : usageRows) {
            result.put(row.getLocationId(), CapacityMetrics.usedOnly(
                    toInt(row.getUsedQuantity()),
                    toInt(row.getReservedQuantity()),
                    toInt(row.getUsedAreaCm2()),
                    toInt(row.getReservedAreaCm2()))
            );
        }
        return result;
    }

    public CapacityMetrics getCapacityMetrics(WarehouseLocation location) {
        if (location == null || location.getId() == null) {
            return CapacityMetrics.empty(null);
        }
        int used = toInt(stockEntryRepository.sumCurrentQuantityByLocationIdExcludingEntry(location.getId(), null));
        int reserved = toInt(stockEntryRepository.sumReservedQuantityByLocationId(location.getId()));
        int usedArea = toInt(stockEntryRepository.sumCurrentAreaByLocationIdExcludingEntry(location.getId(), null));
        return CapacityMetrics.of(location.getCapacityQuantity(), locationArea(location), used, reserved, usedArea, 0);
    }

    public CapacityMetrics withConfiguredCapacity(WarehouseLocation location, CapacityMetrics usageOnly) {
        if (location == null) {
            return CapacityMetrics.empty(null);
        }
        CapacityMetrics safeUsage = usageOnly == null ? CapacityMetrics.usedOnly(0, 0, 0, 0) : usageOnly;
        return CapacityMetrics.of(
                location.getCapacityQuantity(),
                locationArea(location),
                safeUsage.usedQuantity(),
                safeUsage.reservedQuantity(),
                safeUsage.usedAreaCm2(),
                safeUsage.reservedAreaCm2()
        );
    }

    public void validateCanStore(WarehouseLocation location, StockEntry entry) {
        if (location == null || entry == null) {
            return;
        }
        int incomingQuantity = safe(entry.getQuantityCurrent());
        if (incomingQuantity <= 0) {
            return;
        }

        Integer locationArea = locationArea(location);
        Integer productArea = productArea(entry);
        if (locationArea != null && productArea != null) {
            long incomingArea = 1L * incomingQuantity * productArea;
            long usedAreaExcludingEntry = stockEntryRepository.sumCurrentAreaByLocationIdExcludingEntry(location.getId(), entry.getId());
            long projectedArea = usedAreaExcludingEntry + incomingArea;
            if (projectedArea > locationArea) {
                throw new ConflictException(
                        "Location area capacity exceeded: " + location.getCode()
                                + ". CapacityAreaCm2=" + locationArea
                                + ", usedAreaCm2=" + usedAreaExcludingEntry
                                + ", incomingAreaCm2=" + incomingArea
                );
            }
            return;
        }

        if (location.getCapacityQuantity() == null) {
            return;
        }
        long usedExcludingEntry = stockEntryRepository.sumCurrentQuantityByLocationIdExcludingEntry(location.getId(), entry.getId());
        long projectedUsage = usedExcludingEntry + incomingQuantity;
        if (projectedUsage > location.getCapacityQuantity()) {
            throw new ConflictException(
                    "Location capacity exceeded: " + location.getCode()
                            + ". Capacity=" + location.getCapacityQuantity()
                            + ", used=" + usedExcludingEntry
                            + ", incoming=" + incomingQuantity
            );
        }
    }

    private int safe(Integer value) {
        return value == null ? 0 : value;
    }

    private int toInt(Long value) {
        if (value == null) {
            return 0;
        }
        if (value > Integer.MAX_VALUE) {
            return Integer.MAX_VALUE;
        }
        return value.intValue();
    }

    private Integer locationArea(WarehouseLocation location) {
        if (location.getWidthCm() == null || location.getLengthCm() == null) {
            return null;
        }
        return location.getWidthCm() * location.getLengthCm();
    }

    private Integer productArea(StockEntry entry) {
        if (entry.getProduct() == null
                || entry.getProduct().getItemWidthCm() == null
                || entry.getProduct().getItemLengthCm() == null) {
            return null;
        }
        return entry.getProduct().getItemWidthCm() * entry.getProduct().getItemLengthCm();
    }

    public record CapacityMetrics(
            Integer capacityQuantity,
            Integer capacityAreaCm2,
            Integer usedQuantity,
            Integer reservedQuantity,
            Integer availableQuantity,
            Integer usedAreaCm2,
            Integer reservedAreaCm2,
            Integer availableAreaCm2,
            Double occupancyPercent
    ) {
        static CapacityMetrics empty(Integer capacityQuantity) {
            return of(capacityQuantity, null, 0, 0, 0, 0);
        }

        static CapacityMetrics usedOnly(Integer usedQuantity, Integer reservedQuantity, Integer usedAreaCm2, Integer reservedAreaCm2) {
            return new CapacityMetrics(
                    null,
                    null,
                    safeMetric(usedQuantity),
                    safeMetric(reservedQuantity),
                    null,
                    safeMetric(usedAreaCm2),
                    safeMetric(reservedAreaCm2),
                    null,
                    null
            );
        }

        static CapacityMetrics of(Integer capacityQuantity,
                                  Integer capacityAreaCm2,
                                  Integer usedQuantity,
                                  Integer reservedQuantity,
                                  Integer usedAreaCm2,
                                  Integer reservedAreaCm2) {
            int used = safeMetric(usedQuantity);
            int reserved = safeMetric(reservedQuantity);
            int usedArea = safeMetric(usedAreaCm2);
            int reservedArea = safeMetric(reservedAreaCm2);
            Integer capacity = capacityQuantity == null ? null : Math.max(0, capacityQuantity);
            Integer areaCapacity = capacityAreaCm2 == null ? null : Math.max(0, capacityAreaCm2);
            Integer available = capacity == null ? null : Math.max(0, capacity - used);
            Integer availableArea = areaCapacity == null ? null : Math.max(0, areaCapacity - usedArea);
            Double occupancy = occupancy(areaCapacity, usedArea);
            if (occupancy == null) {
                occupancy = occupancy(capacity, used);
            }
            return new CapacityMetrics(capacity, areaCapacity, used, reserved, available, usedArea, reservedArea, availableArea, occupancy);
        }

        private static int safeMetric(Integer value) {
            return value == null ? 0 : value;
        }

        private static Double occupancy(Integer capacity, int used) {
            if (capacity == null) {
                return null;
            }
            if (capacity == 0) {
                return 0.0;
            }
            return Math.round((used * 10000.0 / capacity)) / 100.0;
        }
    }
}
