package com.project.warehouse.orders.purchase.dto;

import com.project.warehouse.orders.purchase.domain.PurchaseOrderStatus;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public record PurchaseOrderResponse(
        Long id,
        String orderNo,
        Long supplierId,
        String supplierName,
        PurchaseOrderStatus status,
        LocalDate expectedDate,
        List<PurchaseOrderItemResponse> items,
        LocalDateTime createdAt
) {}