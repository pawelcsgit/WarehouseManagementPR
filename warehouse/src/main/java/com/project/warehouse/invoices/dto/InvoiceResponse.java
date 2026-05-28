package com.project.warehouse.invoices.dto;

import com.project.warehouse.invoices.domain.InvoiceStatus;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public record InvoiceResponse(
        Long id,
        String invoiceNo,
        Long orderId,
        String orderNo,
        Long supplierId,
        String supplierName,
        InvoiceStatus status,
        String sourceOrderNo,
        LocalDate issueDate,
        LocalDate dueDate,
        String sellerName,
        String sellerTaxId,
        String buyerName,
        String buyerTaxId,
        BigDecimal totalNet,
        BigDecimal totalVat,
        BigDecimal totalGross,
        BigDecimal paidAmount,
        BigDecimal outstandingAmount,
        String sourceFilename,
        List<InvoiceItemResponse> items,
        List<PaymentResponse> payments,
        LocalDateTime createdAt,
        String createdBy,
        LocalDateTime updatedAt,
        String updatedBy
) {}