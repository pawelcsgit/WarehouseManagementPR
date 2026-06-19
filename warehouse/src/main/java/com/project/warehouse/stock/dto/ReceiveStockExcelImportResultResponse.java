package com.project.warehouse.stock.dto;

public record ReceiveStockExcelImportResultResponse(
        int imported,
        int skipped,
        int rowsRead
) {}
