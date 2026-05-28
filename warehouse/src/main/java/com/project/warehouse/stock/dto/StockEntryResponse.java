package com.project.warehouse.stock.dto;

import com.project.warehouse.stock.domain.BatchStatus;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public record StockEntryResponse(
        Long id,
        Long productId,
        String productName,
        String batchNo,
        Integer quantityInitial,
        Integer quantityCurrent,
        Integer quantityReserved,
        Integer quantityAvailable,
        LocalDate expiryDate,
        LocalDate receivedDate,
        String supplier,
        Long supplierId,
        String supplierName,
        Long locationId,
        String locationCode,
        BatchStatus status,
        BigDecimal purchasePrice,
        LocalDateTime createdAt
) {}