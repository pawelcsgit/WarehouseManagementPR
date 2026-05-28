package com.project.warehouse.stock.dto;

import java.time.LocalDateTime;

public record StockEntryTimelineEventResponse(
        LocalDateTime eventAt,
        String eventType,
        String sourceType,
        Long sourceId,
        Integer quantity,
        String description,
        String orderNo,
        String reason,
        String operationId
) {}