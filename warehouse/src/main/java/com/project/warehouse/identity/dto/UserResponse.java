package com.project.warehouse.identity.dto;

import java.time.LocalDateTime;
import java.util.Set;

public record UserResponse(
        Long id,
        String username,
        Boolean enabled,
        Set<String> roles,
        LocalDateTime createdAt
) {}
