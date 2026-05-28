package com.project.warehouse.identity.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AuthRequest(
        @NotBlank @Size(max = 100) String username,
        @NotBlank @Size(max = 200) String password
) {}
