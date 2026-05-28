package com.project.warehouse.identity.dto;

import java.util.Set;

public record AuthResponse(
        String token,
        String username,
        Set<String> roles
) {}