package com.project.warehouse.alert.dto;

import java.time.LocalDateTime;

public record AlertAcknowledgementHistoryResponse(
        Long id,
        Long alertId,
        String acknowledgedBy,
        LocalDateTime acknowledgedAt,
        String createdBy
) {}
