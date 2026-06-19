package com.project.warehouse.catalog.supplier.api;

import com.project.warehouse.catalog.supplier.dto.CreateSupplierRequest;
import com.project.warehouse.stock.dto.StockEntryResponse;
import com.project.warehouse.catalog.supplier.dto.SupplierResponse;
import com.project.warehouse.catalog.supplier.application.SupplierService;
import jakarta.validation.Valid;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.web.bind.annotation.*;
import com.project.warehouse.shared.security.SecurityExpressions;
import org.springframework.security.access.prepost.PreAuthorize;

@RestController
@RequestMapping("/api/suppliers")
public class SupplierController {

    private final SupplierService supplierService;

    public SupplierController(SupplierService supplierService) {
        this.supplierService = supplierService;
    }

    @GetMapping
    @PreAuthorize(SecurityExpressions.SPECIALIST)
    public Page<SupplierResponse> getAll(
            @ParameterObject @PageableDefault(size = 10, sort = "name", direction = Sort.Direction.ASC) Pageable pageable) {
        return supplierService.getAll(pageable);
    }

    @PostMapping
    @PreAuthorize(SecurityExpressions.MANAGER)
    public SupplierResponse create(@Valid @RequestBody CreateSupplierRequest request) {
        return supplierService.create(request);
    }

    @GetMapping("/{id}/deliveries")
    @PreAuthorize(SecurityExpressions.SPECIALIST)
    public Page<StockEntryResponse> getDeliveries(
            @PathVariable Long id,
            @ParameterObject @PageableDefault(size = 10, sort = "receivedDate", direction = Sort.Direction.DESC) Pageable pageable) {
        return supplierService.getDeliveries(id, pageable);
    }
}
