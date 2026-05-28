package com.project.warehouse.reports.dto;

public record ExpirySummaryResponse(
        String categoryCode,
        String categoryName,
        Long expiringSoonCount,
        Long expiredCount
) {}
