package com.project.warehouse.location.application;

import com.project.warehouse.location.dto.CreateWarehouseLocationRequest;
import com.project.warehouse.location.dto.GenerateWarehouseLayoutRequest;
import com.project.warehouse.location.dto.GenerateWarehouseLayoutResponse;
import com.project.warehouse.location.dto.WarehouseLocationResponse;
import com.project.warehouse.location.dto.WarehouseTopologyNodeResponse;
import com.project.warehouse.shared.exception.BadRequestException;
import com.project.warehouse.shared.exception.ConflictException;
import com.project.warehouse.shared.exception.ResourceNotFoundException;
import com.project.warehouse.location.domain.WarehouseLocation;
import com.project.warehouse.location.domain.WarehouseLocationType;
import com.project.warehouse.location.infrastructure.WarehouseLocationRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class WarehouseLocationService {

    private static final String EMPTY_NODE = "-";

    private final WarehouseLocationRepository locationRepository;
    private final WarehouseLocationCapacityService capacityService;

    public WarehouseLocationService(WarehouseLocationRepository locationRepository,
                                    WarehouseLocationCapacityService capacityService) {
        this.locationRepository = locationRepository;
        this.capacityService = capacityService;
    }

    public Page<WarehouseLocationResponse> getAll(Pageable pageable) {
        Map<Long, WarehouseLocationCapacityService.CapacityMetrics> usageByLocation = capacityService.getCapacityMetricsByLocation();
        return locationRepository.findAll(pageable).map(location -> toResponse(location, usageByLocation));
    }

    public List<WarehouseTopologyNodeResponse> getTopology() {
        Map<Long, WarehouseLocationCapacityService.CapacityMetrics> usageByLocation = capacityService.getCapacityMetricsByLocation();
        List<LocationView> locations = locationRepository.findAll(Sort.by(
                        Sort.Order.asc("zone"),
                        Sort.Order.asc("aisle"),
                        Sort.Order.asc("rack"),
                        Sort.Order.asc("shelf"),
                        Sort.Order.asc("bin"),
                        Sort.Order.asc("code")
                ))
                .stream()
                .map(location -> new LocationView(location, toResponse(location, usageByLocation)))
                .toList();

        return buildZoneNodes(locations);
    }

    @Transactional
    public GenerateWarehouseLayoutResponse generateLayout(GenerateWarehouseLayoutRequest request) {
        String codePrefix = normalizeCodePart(request.codePrefix());
        String zone = blankToUpperNull(request.zone());
        String namePrefix = blankToNull(request.namePrefix());
        if (namePrefix == null) {
            namePrefix = "Lokacja";
        }
        WarehouseLocationType type = request.type() == null ? WarehouseLocationType.BULK : request.type();
        boolean active = request.active() == null || request.active();
        int totalRequested = multiplyCounts(
                request.aisleCount(),
                request.racksPerAisle(),
                request.shelvesPerRack(),
                request.binsPerShelf()
        );
        if (totalRequested > 5_000) {
            throw new BadRequestException("Warehouse layout generation is limited to 5000 locations per request");
        }

        int created = 0;
        int skipped = 0;
        for (int aisleNo = 1; aisleNo <= request.aisleCount(); aisleNo++) {
            String aisle = locationSegment("A", aisleNo);
            for (int rackNo = 1; rackNo <= request.racksPerAisle(); rackNo++) {
                String rack = locationSegment("R", rackNo);
                for (int shelfNo = 1; shelfNo <= request.shelvesPerRack(); shelfNo++) {
                    String shelf = locationSegment("S", shelfNo);
                    for (int binNo = 1; binNo <= request.binsPerShelf(); binNo++) {
                        String bin = locationSegment("B", binNo);
                        String code = generatedLocationCode(codePrefix, aisle, rack, shelf, bin);
                        if (locationRepository.existsByCodeIgnoreCase(code)) {
                            skipped++;
                            continue;
                        }

                        WarehouseLocation location = new WarehouseLocation();
                        location.setCode(code);
                        location.setName(namePrefix + " " + code);
                        location.setZone(zone);
                        location.setType(type);
                        location.setAisle(aisle);
                        location.setRack(rack);
                        location.setShelf(shelf);
                        location.setBin(bin);
                        location.setCapacityQuantity(request.capacityQuantity());
                        location.setWidthCm(request.widthCm());
                        location.setLengthCm(request.lengthCm());
                        location.setActive(active);
                        location.setBlocked(false);
                        locationRepository.save(location);
                        created++;
                    }
                }
            }
        }

        return new GenerateWarehouseLayoutResponse(codePrefix, zone, totalRequested, created, skipped);
    }

    @Transactional
    public WarehouseLocationResponse create(CreateWarehouseLocationRequest request) {
        String code = request.code().trim().toUpperCase();
        if (locationRepository.existsByCodeIgnoreCase(code)) {
            throw new ConflictException("Warehouse location already exists: " + code);
        }
        WarehouseLocation location = new WarehouseLocation();
        location.setCode(code);
        location.setName(request.name().trim());
        location.setZone(blankToNull(request.zone()));
        location.setActive(request.active() == null || request.active());
        location.setType(request.type() == null ? WarehouseLocationType.BULK : request.type());
        location.setAisle(blankToUpperNull(request.aisle()));
        location.setRack(blankToUpperNull(request.rack()));
        location.setShelf(blankToUpperNull(request.shelf()));
        location.setBin(blankToUpperNull(request.bin()));
        location.setCapacityQuantity(request.capacityQuantity());
        location.setWidthCm(request.widthCm());
        location.setLengthCm(request.lengthCm());
        location.setBlocked(request.blocked() != null && request.blocked());
        location.setBlockedReason(blankToNull(request.blockedReason()));
        return toResponse(locationRepository.save(location));
    }

    WarehouseLocation getEntity(Long id) {
        return locationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Warehouse location not found: " + id));
    }

    private List<WarehouseTopologyNodeResponse> buildZoneNodes(List<LocationView> locations) {
        return groupedNodes(
                locations,
                view -> nodeKey(view.location().getZone()),
                key -> EMPTY_NODE.equals(key) ? "Brak strefy" : "Strefa " + key,
                "ZONE",
                this::buildAisleNodes
        );
    }

    private List<WarehouseTopologyNodeResponse> buildAisleNodes(List<LocationView> locations) {
        return groupedNodes(
                locations,
                view -> nodeKey(view.location().getAisle()),
                key -> EMPTY_NODE.equals(key) ? "Brak alejki" : "Alejka " + key,
                "AISLE",
                this::buildRackNodes
        );
    }

    private List<WarehouseTopologyNodeResponse> buildRackNodes(List<LocationView> locations) {
        return groupedNodes(
                locations,
                view -> nodeKey(view.location().getRack()),
                key -> EMPTY_NODE.equals(key) ? "Brak regalu" : "Regal " + key,
                "RACK",
                this::buildShelfNodes
        );
    }

    private List<WarehouseTopologyNodeResponse> buildShelfNodes(List<LocationView> locations) {
        return groupedNodes(
                locations,
                view -> nodeKey(view.location().getShelf()),
                key -> EMPTY_NODE.equals(key) ? "Brak polki" : "Polka " + key,
                "SHELF",
                this::buildLocationNodes
        );
    }

    private List<WarehouseTopologyNodeResponse> buildLocationNodes(List<LocationView> locations) {
        return locations.stream()
                .sorted(Comparator.comparing(view -> view.location().getCode()))
                .map(view -> {
                    WarehouseLocationResponse response = view.response();
                    return new WarehouseTopologyNodeResponse(
                            "LOCATION",
                            response.code(),
                            response.code() + " - " + response.name(),
                            response.capacityQuantity(),
                            response.usedQuantity(),
                            response.reservedQuantity(),
                            response.availableQuantity(),
                            response.capacityAreaCm2(),
                            response.usedAreaCm2(),
                            response.reservedAreaCm2(),
                            response.availableAreaCm2(),
                            response.occupancyPercent(),
                            response,
                            List.of()
                    );
                })
                .toList();
    }

    private List<WarehouseTopologyNodeResponse> groupedNodes(List<LocationView> locations,
                                                            Function<LocationView, String> keyExtractor,
                                                            Function<String, String> labelFactory,
                                                            String nodeType,
                                                            Function<List<LocationView>, List<WarehouseTopologyNodeResponse>> childFactory) {
        Map<String, List<LocationView>> grouped = locations.stream()
                .collect(Collectors.groupingBy(keyExtractor, LinkedHashMap::new, Collectors.toList()));

        List<WarehouseTopologyNodeResponse> result = new ArrayList<>();
        for (Map.Entry<String, List<LocationView>> entry : grouped.entrySet()) {
            List<WarehouseTopologyNodeResponse> children = childFactory.apply(entry.getValue());
            AggregatedCapacity capacity = aggregate(children);
            result.add(new WarehouseTopologyNodeResponse(
                    nodeType,
                    entry.getKey(),
                    labelFactory.apply(entry.getKey()),
                    capacity.capacityQuantity(),
                    capacity.usedQuantity(),
                    capacity.reservedQuantity(),
                    capacity.availableQuantity(),
                    capacity.capacityAreaCm2(),
                    capacity.usedAreaCm2(),
                    capacity.reservedAreaCm2(),
                    capacity.availableAreaCm2(),
                    capacity.occupancyPercent(),
                    null,
                    children
            ));
        }
        return result;
    }

    private AggregatedCapacity aggregate(List<WarehouseTopologyNodeResponse> children) {
        int used = children.stream().map(WarehouseTopologyNodeResponse::usedQuantity).filter(v -> v != null).mapToInt(Integer::intValue).sum();
        int reserved = children.stream().map(WarehouseTopologyNodeResponse::reservedQuantity).filter(v -> v != null).mapToInt(Integer::intValue).sum();
        boolean hasCapacity = children.stream().anyMatch(child -> child.capacityQuantity() != null);
        Integer capacity = hasCapacity
                ? children.stream().map(WarehouseTopologyNodeResponse::capacityQuantity).filter(v -> v != null).mapToInt(Integer::intValue).sum()
                : null;
        boolean hasAreaCapacity = children.stream().anyMatch(child -> child.capacityAreaCm2() != null);
        Integer capacityArea = hasAreaCapacity
                ? children.stream().map(WarehouseTopologyNodeResponse::capacityAreaCm2).filter(v -> v != null).mapToInt(Integer::intValue).sum()
                : null;
        int usedArea = children.stream().map(WarehouseTopologyNodeResponse::usedAreaCm2).filter(v -> v != null).mapToInt(Integer::intValue).sum();
        int reservedArea = children.stream().map(WarehouseTopologyNodeResponse::reservedAreaCm2).filter(v -> v != null).mapToInt(Integer::intValue).sum();
        Integer available = capacity == null ? null : Math.max(0, capacity - used);
        Integer availableArea = capacityArea == null ? null : Math.max(0, capacityArea - usedArea);
        Double occupancy = capacityArea == null || capacityArea == 0 ? null : Math.round((usedArea * 10000.0 / capacityArea)) / 100.0;
        if (occupancy == null) {
            occupancy = capacity == null || capacity == 0 ? null : Math.round((used * 10000.0 / capacity)) / 100.0;
        }
        return new AggregatedCapacity(capacity, used, reserved, available, capacityArea, usedArea, reservedArea, availableArea, occupancy);
    }

    private WarehouseLocationResponse toResponse(WarehouseLocation location) {
        return toResponse(location, Map.of());
    }

    private WarehouseLocationResponse toResponse(WarehouseLocation location,
                                                 Map<Long, WarehouseLocationCapacityService.CapacityMetrics> usageByLocation) {
        WarehouseLocationCapacityService.CapacityMetrics metrics = capacityService.withConfiguredCapacity(
                location,
                usageByLocation.get(location.getId())
        );
        return new WarehouseLocationResponse(
                location.getId(),
                location.getCode(),
                location.getName(),
                location.getZone(),
                location.getActive(),
                location.getType() == null ? WarehouseLocationType.BULK : location.getType(),
                location.getAisle(),
                location.getRack(),
                location.getShelf(),
                location.getBin(),
                location.getWidthCm(),
                location.getLengthCm(),
                metrics.capacityAreaCm2(),
                metrics.capacityQuantity(),
                metrics.usedQuantity(),
                metrics.reservedQuantity(),
                metrics.availableQuantity(),
                metrics.usedAreaCm2(),
                metrics.reservedAreaCm2(),
                metrics.availableAreaCm2(),
                metrics.occupancyPercent(),
                Boolean.TRUE.equals(location.getBlocked()),
                location.getBlockedReason(),
                location.getCreatedAt()
        );
    }

    private int multiplyCounts(Integer aisleCount, Integer racksPerAisle, Integer shelvesPerRack, Integer binsPerShelf) {
        long total = 1L * aisleCount * racksPerAisle * shelvesPerRack * binsPerShelf;
        if (total > Integer.MAX_VALUE) {
            throw new BadRequestException("Warehouse layout request is too large");
        }
        return (int) total;
    }

    private String normalizeCodePart(String value) {
        String normalized = value == null ? "" : value.trim().toUpperCase().replaceAll("[^A-Z0-9_-]", "-");
        if (normalized.isBlank()) {
            throw new BadRequestException("Code prefix is required");
        }
        return normalized;
    }

    private String locationSegment(String prefix, int number) {
        return prefix + String.format("%02d", number);
    }

    private String generatedLocationCode(String prefix, String aisle, String rack, String shelf, String bin) {
        return String.join("-", prefix, aisle, rack, shelf, bin);
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private String blankToUpperNull(String value) {
        return value == null || value.isBlank() ? null : value.trim().toUpperCase();
    }

    private String nodeKey(String value) {
        return value == null || value.isBlank() ? EMPTY_NODE : value.trim().toUpperCase();
    }

    private record LocationView(WarehouseLocation location, WarehouseLocationResponse response) {}

    private record AggregatedCapacity(
            Integer capacityQuantity,
            Integer usedQuantity,
            Integer reservedQuantity,
            Integer availableQuantity,
            Integer capacityAreaCm2,
            Integer usedAreaCm2,
            Integer reservedAreaCm2,
            Integer availableAreaCm2,
            Double occupancyPercent
    ) {}
}
