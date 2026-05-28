package com.project.warehouse.admin.time.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;

public record TimeOverrideRequest(
        LocalDate date,
        LocalDateTime dateTime
) {}
