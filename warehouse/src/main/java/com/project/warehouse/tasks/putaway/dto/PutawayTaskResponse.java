package com.project.warehouse.tasks.putaway.dto;

import com.project.warehouse.tasks.putaway.domain.PutawayTaskStatus;

import java.time.LocalDateTime;

public record PutawayTaskResponse(
        Long id,
        String taskNo,
        PutawayTaskStatus status,
        Long stockEntryId,
        String batchNo,
        Long productId,
        String productName,
        Integer quantity,
        Long targetLocationId,
        String targetLocationCode,
        String assignedTo,
        LocalDateTime completedAt,
        String completedBy,
        String notes,
        LocalDateTime createdAt
) {}