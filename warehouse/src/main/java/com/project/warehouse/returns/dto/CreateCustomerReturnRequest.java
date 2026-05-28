package com.project.warehouse.returns.dto;

import com.project.warehouse.returns.domain.CustomerReturnQuality;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;

public record CreateCustomerReturnRequest(
        Long orderId,
        @NotNull Long productId,
        Long stockEntryId,
        @NotNull @Positive Integer quantity,
        @NotNull CustomerReturnQuality quality,
        @Size(max = 64) String batchNo,
        LocalDate expiryDate,
        BigDecimal purchasePrice,
        @Size(max = 300) String reason
) {}