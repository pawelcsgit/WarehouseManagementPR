package com.project.warehouse.alert.domain;

import com.project.warehouse.catalog.product.domain.Product;
import com.project.warehouse.shared.audit.AuditableEntity;
import com.project.warehouse.stock.domain.StockEntry;
import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(
        name = "alerts",
        indexes = {
                @Index(name = "idx_alert_type_ack_created", columnList = "alert_type,acknowledged,created_at"),
                @Index(name = "idx_alert_product", columnList = "product_id"),
                @Index(name = "idx_alert_stock_entry", columnList = "stock_entry_id")
        }
)
public class Alert extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // LOW_STOCK belongs to a product.
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "product_id")
    private Product product;

    // EXPIRING_SOON and EXPIRED belong to a stock entry.
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "stock_entry_id")
    private StockEntry stockEntry;

    @Enumerated(EnumType.STRING)
    @Column(name = "alert_type", nullable = false, length = 20)
    private AlertType alertType;

    @Column(nullable = false)
    private Boolean acknowledged = false;

    @Column(name = "acknowledged_by", length = 100)
    private String acknowledgedBy;

    @Column(name = "acknowledged_at")
    private LocalDateTime acknowledgedAt;

    public Alert() {
    }

    @PrePersist
    protected void onCreate() {
        if (acknowledged == null) {
            acknowledged = false;
        }
    }

    public Long getId() {
        return id;
    }

    public Product getProduct() {
        return product;
    }

    public StockEntry getStockEntry() {
        return stockEntry;
    }

    public AlertType getAlertType() {
        return alertType;
    }

    public Boolean getAcknowledged() {
        return acknowledged;
    }

    public String getAcknowledgedBy() {
        return acknowledgedBy;
    }

    public LocalDateTime getAcknowledgedAt() {
        return acknowledgedAt;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public void setProduct(Product product) {
        this.product = product;
    }

    public void setStockEntry(StockEntry stockEntry) {
        this.stockEntry = stockEntry;
    }

    public void setAlertType(AlertType alertType) {
        this.alertType = alertType;
    }

    public void setAcknowledged(Boolean acknowledged) {
        this.acknowledged = acknowledged;
    }

    public void setAcknowledgedBy(String acknowledgedBy) {
        this.acknowledgedBy = acknowledgedBy;
    }

    public void setAcknowledgedAt(LocalDateTime acknowledgedAt) {
        this.acknowledgedAt = acknowledgedAt;
    }
}
