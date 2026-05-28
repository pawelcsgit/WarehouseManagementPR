package com.project.warehouse.admin.time.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;

public record TimeStatusResponse(
        LocalDateTime now,
        LocalDate today,
        boolean overrideActive,
        String source,
        String zoneId
) {}
