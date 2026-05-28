package com.project.warehouse.identity.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.Set;

public record CreateUserRequest(
        @NotBlank @Size(max = 100) String username,
        @NotBlank @Size(min = 6, max = 200) String password,
        @NotNull Boolean enabled,
        @NotEmpty Set<@NotBlank String> roles
) {}
