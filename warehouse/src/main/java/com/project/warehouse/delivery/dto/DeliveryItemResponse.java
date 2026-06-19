package com.project.warehouse.delivery.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record DeliveryItemResponse(
        Long id,
        Long productId,
        String productName,
        String barcode,
        String batchNo,
        Integer quantity,
        LocalDate expiryDate,
        BigDecimal purchasePrice
) {}
