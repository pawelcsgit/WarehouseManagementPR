package com.project.warehouse.tasks.putaway.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreatePutawayTaskRequest(
        @NotNull Long stockEntryId,
        Long targetLocationId,
        @Size(max = 120) String assignedTo,
        @Size(max = 500) String notes
) {}