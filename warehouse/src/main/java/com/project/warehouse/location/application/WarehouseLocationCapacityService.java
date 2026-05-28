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
            result.put(row.getLocationId(), CapacityMetrics.usedOnly(toInt(row.getUsedQuantity()), toInt(row.getReservedQuantity())));
        }
        return result;
    }

    public CapacityMetrics getCapacityMetrics(WarehouseLocation location) {
        if (location == null || location.getId() == null) {
            return CapacityMetrics.empty(null);
        }
        int used = toInt(stockEntryRepository.sumCurrentQuantityByLocationIdExcludingEntry(location.getId(), null));
        int reserved = toInt(stockEntryRepository.sumReservedQuantityByLocationId(location.getId()));
        return CapacityMetrics.of(location.getCapacityQuantity(), used, reserved);
    }

    public CapacityMetrics withConfiguredCapacity(WarehouseLocation location, CapacityMetrics usageOnly) {
        if (location == null) {
            return CapacityMetrics.empty(null);
        }
        CapacityMetrics safeUsage = usageOnly == null ? CapacityMetrics.usedOnly(0, 0) : usageOnly;
        return CapacityMetrics.of(location.getCapacityQuantity(), safeUsage.usedQuantity(), safeUsage.reservedQuantity());
    }

    public void validateCanStore(WarehouseLocation location, StockEntry entry) {
        if (location == null || entry == null || location.getCapacityQuantity() == null) {
            return;
        }
        int incomingQuantity = safe(entry.getQuantityCurrent());
        if (incomingQuantity <= 0) {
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

    public record CapacityMetrics(
            Integer capacityQuantity,
            Integer usedQuantity,
            Integer reservedQuantity,
            Integer availableQuantity,
            Double occupancyPercent
    ) {
        static CapacityMetrics empty(Integer capacityQuantity) {
            return of(capacityQuantity, 0, 0);
        }

        static CapacityMetrics usedOnly(Integer usedQuantity, Integer reservedQuantity) {
            return new CapacityMetrics(null, safeMetric(usedQuantity), safeMetric(reservedQuantity), null, null);
        }

        static CapacityMetrics of(Integer capacityQuantity, Integer usedQuantity, Integer reservedQuantity) {
            int used = safeMetric(usedQuantity);
            int reserved = safeMetric(reservedQuantity);
            if (capacityQuantity == null) {
                return new CapacityMetrics(null, used, reserved, null, null);
            }
            int capacity = Math.max(0, capacityQuantity);
            int available = Math.max(0, capacity - used);
            double occupancy = capacity == 0 ? 0.0 : Math.round((used * 10000.0 / capacity)) / 100.0;
            return new CapacityMetrics(capacity, used, reserved, available, occupancy);
        }

        private static int safeMetric(Integer value) {
            return value == null ? 0 : value;
        }
    }
}