package com.project.warehouse.invoices.domain;

public enum InvoiceStatus {
    IMPORTED,
    MATCHED,
    APPROVED,
    PARTIALLY_PAID,
    PAID,
    REJECTED
}