package com.project.warehouse.documents.dto;

import com.project.warehouse.documents.domain.WarehouseDocumentType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

public record CreateWarehouseDocumentRequest(
        @NotNull WarehouseDocumentType type,
        @Size(max = 180) String counterparty,
        Long sourceLocationId,
        Long targetLocationId,
        @Size(max = 500) String notes,
        @NotEmpty List<@Valid CreateWarehouseDocumentItemRequest> items
) {}