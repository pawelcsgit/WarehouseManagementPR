package com.project.warehouse.tasks.picking.dto;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

public record ConfirmPickTaskRequest(
        @PositiveOrZero Integer pickedQuantity,
        @Size(max = 120) String pickedBy,
        @Size(max = 64) String sourceLocationCode,
        @Pattern(regexp = "\\d{13}", message = "Barcode must be a 13-digit EAN-13 code") String barcode,
        @Size(max = 80) String batchNo,
        @Size(max = 255) String shortageReason
) {}
