package com.project.warehouse.invoices.dto;

public record InvoiceImportResultResponse(
        int imported,
        int skipped,
        int rowsRead
) {}