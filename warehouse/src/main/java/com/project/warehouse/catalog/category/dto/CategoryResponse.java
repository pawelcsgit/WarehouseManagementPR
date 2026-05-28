package com.project.warehouse.catalog.category.dto;

import java.time.LocalDateTime;

public record CategoryResponse(
        Long id,
        String name,
        String code,
        LocalDateTime createdAt
) {}