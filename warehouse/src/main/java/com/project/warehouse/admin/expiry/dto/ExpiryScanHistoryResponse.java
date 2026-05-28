package com.project.warehouse.admin.expiry.dto;

import java.time.LocalDateTime;

public record ExpiryScanHistoryResponse(
        Long id,
        String triggerSource,
        Integer warnDays,
        Integer queuedAlerts,
        LocalDateTime scannedAt,
        String createdBy
) {}
