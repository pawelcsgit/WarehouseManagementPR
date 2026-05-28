package com.project.warehouse.invoices.dto;

import java.math.BigDecimal;

public record InvoiceItemResponse(
        Long id,
        String productName,
        Integer quantity,
        BigDecimal unitPriceNet,
        BigDecimal vatRate,
        BigDecimal lineNet,
        BigDecimal lineVat,
        BigDecimal lineGross
) {}