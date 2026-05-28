package com.project.warehouse.shared.exception;

import java.time.LocalDateTime;
import java.util.Map;

public record ApiErrorResponse(
        String code,
        String message,
        LocalDateTime timestamp,
        Map<String, String> details
) {}
