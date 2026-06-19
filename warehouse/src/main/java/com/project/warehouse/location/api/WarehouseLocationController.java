package com.project.warehouse.location.api;

import com.project.warehouse.location.dto.CreateWarehouseLocationRequest;
import com.project.warehouse.location.dto.GenerateWarehouseLayoutRequest;
import com.project.warehouse.location.dto.GenerateWarehouseLayoutResponse;
import com.project.warehouse.location.dto.WarehouseLocationResponse;
import com.project.warehouse.location.dto.WarehouseTopologyNodeResponse;
import com.project.warehouse.location.application.WarehouseLocationService;
import jakarta.validation.Valid;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import com.project.warehouse.shared.security.SecurityExpressions;
import org.springframework.security.access.prepost.PreAuthorize;

@RestController
@RequestMapping("/api/locations")
public class WarehouseLocationController {

    private final WarehouseLocationService locationService;

    public WarehouseLocationController(WarehouseLocationService locationService) {
        this.locationService = locationService;
    }

    @GetMapping
    @PreAuthorize(SecurityExpressions.SPECIALIST)
    public Page<WarehouseLocationResponse> getAll(
            @ParameterObject @PageableDefault(size = 10, sort = "code", direction = Sort.Direction.ASC) Pageable pageable) {
        return locationService.getAll(pageable);
    }

    @GetMapping("/topology")
    @PreAuthorize(SecurityExpressions.MANAGER)
    public List<WarehouseTopologyNodeResponse> topology() {
        return locationService.getTopology();
    }

    @PostMapping
    @PreAuthorize(SecurityExpressions.MANAGER)
    public WarehouseLocationResponse create(@Valid @RequestBody CreateWarehouseLocationRequest request) {
        return locationService.create(request);
    }

    @PostMapping("/generate")
    @PreAuthorize(SecurityExpressions.MANAGER)
    public GenerateWarehouseLayoutResponse generate(@Valid @RequestBody GenerateWarehouseLayoutRequest request) {
        return locationService.generateLayout(request);
    }
}
