package com.project.warehouse.cart.dto;

import com.project.warehouse.cart.domain.CartStatus;

import java.time.LocalDateTime;
import java.util.List;

public record CartResponse(
        Long id,
        String username,
        CartStatus status,
        List<CartItemResponse> items,
        Integer totalQuantity,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {}
