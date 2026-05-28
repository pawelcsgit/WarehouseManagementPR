package com.project.warehouse.replenishment.dto;

import jakarta.validation.constraints.FutureOrPresent;
import java.time.LocalDate;
import java.util.List;

public record CreateReplenishmentPurchaseOrdersRequest(
        List<Long> productIds,
        Long supplierId,
        @FutureOrPresent LocalDate expectedDate
) {}