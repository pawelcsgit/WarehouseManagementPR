package com.project.warehouse.disposal.dto;

import jakarta.validation.constraints.Size;

public record DisposalDecisionRequest(
        @Size(max = 300) String notes,
        @Size(max = 100) String decidedBy
) {}