package com.project.warehouse.documents.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record WarehouseDocumentItemResponse(
        Long id,
        Long productId,
        String productName,
        String barcode,
        Long stockEntryId,
        String batchNo,
        Integer quantity,
        LocalDate expiryDate,
        BigDecimal purchasePrice,
        Long sourceLocationId,
        String sourceLocationCode,
        Long targetLocationId,
        String targetLocationCode
) {}