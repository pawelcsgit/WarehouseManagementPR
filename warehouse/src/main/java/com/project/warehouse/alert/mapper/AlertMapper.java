package com.project.warehouse.alert.mapper;

import com.project.warehouse.alert.dto.AlertResponse;
import com.project.warehouse.alert.dto.AcknowledgeAlertRequest;
import com.project.warehouse.alert.domain.Alert;
import com.project.warehouse.alert.domain.AlertType;
import com.project.warehouse.catalog.product.domain.Product;
import com.project.warehouse.stock.domain.StockEntry;

import java.time.LocalDateTime;

public final class AlertMapper {

    private AlertMapper() {
    }

    public static Alert toEntity(Product product, StockEntry stockEntry, AlertType alertType) {
        Alert alert = new Alert();
        alert.setProduct(product);
        alert.setStockEntry(stockEntry);
        alert.setAlertType(alertType);
        alert.setAcknowledged(false);
        return alert;
    }

    public static void applyAcknowledgement(Alert alert, AcknowledgeAlertRequest request, LocalDateTime acknowledgedAt) {
        alert.setAcknowledged(true);
        alert.setAcknowledgedBy(request.acknowledgedBy());
        alert.setAcknowledgedAt(acknowledgedAt);
    }

    public static AlertResponse toResponse(Alert alert) {
        Long productId = alert.getProduct() != null ? alert.getProduct().getId() : null;
        Long stockEntryId = alert.getStockEntry() != null ? alert.getStockEntry().getId() : null;
        String batchNo = alert.getStockEntry() != null ? alert.getStockEntry().getBatchNo() : null;

        return new AlertResponse(
                alert.getId(),
                productId,
                stockEntryId,
                batchNo,
                alert.getAlertType(),
                alert.getAcknowledged(),
                alert.getAcknowledgedBy(),
                alert.getAcknowledgedAt(),
                alert.getCreatedAt()
        );
    }
}
