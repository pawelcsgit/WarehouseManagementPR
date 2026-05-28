package com.project.warehouse.stock.dto;

public record IssueStockResponse(
        String operationId,
        Long productId,
        Integer requestedQuantity,
        Integer issuedQuantity,
        Integer remainingQuantity
) {}
