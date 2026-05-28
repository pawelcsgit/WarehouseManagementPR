package com.project.warehouse.invoices.dto;

import com.project.warehouse.invoices.domain.PaymentMethod;

import java.math.BigDecimal;
import java.time.LocalDate;

public record PaymentResponse(
        Long id,
        LocalDate paymentDate,
        BigDecimal amount,
        PaymentMethod method,
        String reference
) {}