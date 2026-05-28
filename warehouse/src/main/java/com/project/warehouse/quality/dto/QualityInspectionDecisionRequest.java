package com.project.warehouse.quality.dto;

import jakarta.validation.constraints.Size;

public record QualityInspectionDecisionRequest(
        @Size(max = 500) String notes,
        @Size(max = 100) String decisionBy
) {}