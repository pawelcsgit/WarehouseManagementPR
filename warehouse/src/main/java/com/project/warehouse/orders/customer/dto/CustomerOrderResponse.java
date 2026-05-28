package com.project.warehouse.orders.customer.dto;

import com.project.warehouse.orders.customer.domain.CustomerOrderStatus;

import java.time.LocalDateTime;
import java.util.List;

public record CustomerOrderResponse(
        Long id,
        String orderNo,
        String customerName,
        CustomerOrderStatus status,
        List<CustomerOrderItemResponse> items,
        List<CustomerOrderStatusHistoryResponse> statusHistory,
        LocalDateTime createdAt,
        String createdBy,
        LocalDateTime updatedAt,
        String updatedBy
) {}
