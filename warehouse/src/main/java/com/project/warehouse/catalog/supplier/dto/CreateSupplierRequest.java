package com.project.warehouse.catalog.supplier.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateSupplierRequest(
        @NotBlank @Size(max = 180) String name,
        @Size(max = 32) String taxId,
        @Size(max = 180) String email,
        @Size(max = 40) String phone,
        Boolean active
) {}