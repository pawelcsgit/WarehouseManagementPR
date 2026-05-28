package com.project.warehouse.admin.expiry.dto;

import java.time.LocalDateTime;

public record ExpiryScanResponse(
        int queuedAlerts,
        int warnDaysUsed,
        LocalDateTime scannedAt
) {}
