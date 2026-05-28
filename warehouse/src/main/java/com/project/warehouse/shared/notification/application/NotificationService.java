package com.project.warehouse.shared.notification.application;

import com.project.warehouse.alert.domain.Alert;
import com.project.warehouse.alert.domain.AlertType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class NotificationService {

    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);

    public void notifyAlert(Alert alert) {
        String productName = alert.getProduct() == null ? "-" : alert.getProduct().getName();
        String batchNo = alert.getStockEntry() == null ? "-" : alert.getStockEntry().getBatchNo();
        String expiryDate = alert.getStockEntry() == null ? "-" : String.valueOf(alert.getStockEntry().getExpiryDate());

        log.warn("WAREHOUSE NOTIFICATION [{}] product={} batch={} expiry={} message={}",
                alert.getAlertType(),
                productName,
                batchNo,
                expiryDate,
                notificationMessage(alert.getAlertType()));
    }

    private String notificationMessage(AlertType type) {
        return switch (type) {
            case EXPIRED -> "Product batch is expired";
            case EXPIRING_SOON -> "Product batch expires soon";
            case LOW_STOCK -> "Product is missing or below minimum stock level";
        };
    }
}
