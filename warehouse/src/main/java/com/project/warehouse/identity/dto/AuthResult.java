package com.project.warehouse.identity.dto;

import java.util.Set;

public record AuthResult(
        String token,
        String refreshToken,
        String username,
        Set<String> roles
) {
    public AuthResponse toResponse() {
        return new AuthResponse(token, username, roles);
    }
}