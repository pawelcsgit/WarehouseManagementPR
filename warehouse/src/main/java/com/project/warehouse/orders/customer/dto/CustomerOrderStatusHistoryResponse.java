package com.project.warehouse.orders.customer.dto;

import com.project.warehouse.orders.customer.domain.CustomerOrderStatus;

import java.time.LocalDateTime;

public record CustomerOrderStatusHistoryResponse(
        CustomerOrderStatus oldStatus,
        CustomerOrderStatus newStatus,
        LocalDateTime changedAt,
        String changedBy
) {}
