package com.project.warehouse.documents.dto;

import com.project.warehouse.documents.domain.WarehouseDocumentStatus;
import com.project.warehouse.documents.domain.WarehouseDocumentType;

import java.time.LocalDateTime;
import java.util.List;

public record WarehouseDocumentResponse(
        Long id,
        String documentNo,
        WarehouseDocumentType type,
        WarehouseDocumentStatus status,
        LocalDateTime issuedAt,
        LocalDateTime completedAt,
        String counterparty,
        Long sourceLocationId,
        String sourceLocationCode,
        Long targetLocationId,
        String targetLocationCode,
        String notes,
        List<WarehouseDocumentItemResponse> items,
        LocalDateTime createdAt
) {}