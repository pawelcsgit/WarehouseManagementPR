package com.project.warehouse.tasks.picking.dto;

import com.project.warehouse.tasks.picking.domain.PickTaskStatus;

import java.time.LocalDateTime;

public record PickTaskResponse(
        Long id,
        String taskNo,
        PickTaskStatus status,
        Long orderId,
        String orderNo,
        Long orderItemId,
        Long productId,
        String productName,
        String barcode,
        Long stockEntryId,
        String batchNo,
        Long sourceLocationId,
        String sourceLocationCode,
        Integer quantityRequested,
        Integer quantityPicked,
        String assignedTo,
        LocalDateTime pickedAt,
        String pickedBy,
        String shortageReason,
        LocalDateTime createdAt
) {}