package com.project.warehouse.stock.domain;

import com.project.warehouse.catalog.product.domain.Product;
import com.project.warehouse.shared.audit.AuditableEntity;
import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(
        name = "stock_movements",
        indexes = {
                @Index(name = "idx_stock_movement_product_moved_at", columnList = "product_id,moved_at"),
                @Index(name = "idx_stock_movement_entry_moved_at", columnList = "stock_entry_id,moved_at"),
                @Index(name = "idx_stock_movement_operation_id", columnList = "operation_id")
        }
)
public class StockMovement extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "stock_entry_id", nullable = false)
    private StockEntry stockEntry;

    @Enumerated(EnumType.STRING)
    @Column(name = "movement_type", nullable = false, length = 10)
    private MovementType movementType;

    @Column(nullable = false)
    private Integer quantity;

    @Column(name = "moved_at", nullable = false)
    private LocalDateTime movedAt;

    @Column(length = 255)
    private String reason;

    @Column(name = "operation_id", nullable = false, length = 64)
    private String operationId;

    public StockMovement() {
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

    public MovementType getMovementType() {
        return movementType;
    }

    public Integer getQuantity() {
        return quantity;
    }

    public LocalDateTime getMovedAt() {
        return movedAt;
    }

    public String getReason() {
        return reason;
    }

    public String getOperationId() {
        return operationId;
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

    public void setMovementType(MovementType movementType) {
        this.movementType = movementType;
    }

    public void setQuantity(Integer quantity) {
        this.quantity = quantity;
    }

    public void setMovedAt(LocalDateTime movedAt) {
        this.movedAt = movedAt;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }

    public void setOperationId(String operationId) {
        this.operationId = operationId;
    }
}
