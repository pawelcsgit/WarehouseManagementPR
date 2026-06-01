package com.project.warehouse.disposal.dto;

import com.project.warehouse.disposal.domain.DisposalReason;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateDisposalRequest(
        @NotNull Long stockEntryId,
        DisposalReason reason,
        @Size(max = 300) String notes
) {}