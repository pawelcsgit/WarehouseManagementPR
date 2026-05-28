package com.project.warehouse.tasks.putaway.dto;

import jakarta.validation.constraints.Size;

public record ConfirmPutawayTaskRequest(
        Long targetLocationId,
        @Size(max = 64) String locationCode,
        @Size(max = 120) String completedBy,
        @Size(max = 500) String notes
) {}