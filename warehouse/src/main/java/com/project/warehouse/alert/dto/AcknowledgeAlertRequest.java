package com.project.warehouse.alert.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AcknowledgeAlertRequest(
        @NotBlank @Size(max = 100) String acknowledgedBy
) {}
