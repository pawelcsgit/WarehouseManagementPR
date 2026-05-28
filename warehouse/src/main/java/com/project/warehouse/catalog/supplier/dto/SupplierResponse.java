package com.project.warehouse.catalog.supplier.dto;

import java.time.LocalDateTime;

public record SupplierResponse(
        Long id,
        String name,
        String taxId,
        String email,
        String phone,
        Boolean active,
        LocalDateTime createdAt
) {}