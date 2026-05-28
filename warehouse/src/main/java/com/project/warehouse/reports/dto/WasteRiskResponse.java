package com.project.warehouse.reports.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record WasteRiskResponse(
        Long stockEntryId,
        Long productId,
        String productName,
        LocalDate expiryDate,
        Integer quantityCurrent,
        BigDecimal estimatedLoss
) {}
