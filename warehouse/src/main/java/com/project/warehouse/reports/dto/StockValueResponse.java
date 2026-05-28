package com.project.warehouse.reports.dto;

import java.math.BigDecimal;

public record StockValueResponse(
        String categoryCode,
        String categoryName,
        BigDecimal totalValue
) {}
