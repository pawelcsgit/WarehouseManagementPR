package com.project.warehouse.inventory.api;

import com.project.warehouse.inventory.dto.CountInventoryItemRequest;
import com.project.warehouse.inventory.dto.CreateInventoryCountRequest;
import com.project.warehouse.inventory.dto.InventoryCountResponse;
import com.project.warehouse.inventory.application.InventoryCountService;
import jakarta.validation.Valid;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.web.bind.annotation.*;
import com.project.warehouse.shared.security.SecurityExpressions;
import org.springframework.security.access.prepost.PreAuthorize;

@PreAuthorize(SecurityExpressions.MANAGER)
@RestController
@RequestMapping("/api/inventory-counts")
public class InventoryCountController {
    private final InventoryCountService inventoryCountService;
    public InventoryCountController(InventoryCountService inventoryCountService) { this.inventoryCountService = inventoryCountService; }
    @PostMapping public InventoryCountResponse create(@Valid @RequestBody CreateInventoryCountRequest request) { return inventoryCountService.create(request); }
    @GetMapping public Page<InventoryCountResponse> getAll(@ParameterObject @PageableDefault(size = 10, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) { return inventoryCountService.getAll(pageable); }
    @GetMapping("/{id}") public InventoryCountResponse getById(@PathVariable Long id) { return inventoryCountService.getById(id); }
    @PatchMapping("/{id}/items/{itemId}/count") public InventoryCountResponse countItem(@PathVariable Long id, @PathVariable Long itemId, @Valid @RequestBody CountInventoryItemRequest request) { return inventoryCountService.countItem(id, itemId, request); }
    @PostMapping("/{id}/approve") public InventoryCountResponse approve(@PathVariable Long id) { return inventoryCountService.approve(id); }
    @PatchMapping("/{id}/cancel") public InventoryCountResponse cancel(@PathVariable Long id) { return inventoryCountService.cancel(id); }
}