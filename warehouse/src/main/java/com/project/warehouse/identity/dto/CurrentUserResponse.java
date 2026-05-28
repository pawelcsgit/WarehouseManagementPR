package com.project.warehouse.identity.dto;

import java.util.Set;

public record CurrentUserResponse(
        String username,
        Set<String> roles
) {}
