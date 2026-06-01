package com.project.warehouse.disposal.domain;

import com.project.warehouse.catalog.product.domain.Product;
import com.project.warehouse.shared.audit.AuditableEntity;
import com.project.warehouse.stock.domain.StockEntry;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

@Entity
@Table(
        name = "disposals",
        indexes = {
                @Index(name = "idx_disposal_status_created", columnList = "status,created_at"),
                @Index(name = "idx_disposal_stock_entry", columnList = "stock_entry_id"),
                @Index(name = "idx_disposal_product", columnList = "product_id"),
                @Index(name = "idx_disposal_no", columnList = "disposal_no")
        }
)
public class Disposal extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "disposal_no", nullable = false, unique = true, length = 40)
    private String disposalNo;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "stock_entry_id", nullable = false)
    private StockEntry stockEntry;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;

    @Column(nullable = false)
    private Integer quantity;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private DisposalReason reason;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private DisposalStatus status;

    @Column(length = 300)
    private String notes;

    @Column(name = "source", length = 60)
    private String source;

    @Column(name = "executed_at")
    private LocalDateTime executedAt;

    @Column(name = "executed_by", length = 100)
    private String executedBy;

    @Column(name = "cancelled_at")
    private LocalDateTime cancelledAt;

    @Column(name = "cancelled_by", length = 100)
    private String cancelledBy;

    public Long getId() { return id; }
    public String getDisposalNo() { return disposalNo; }
    public StockEntry getStockEntry() { return stockEntry; }
    public Product getProduct() { return product; }
    public Integer getQuantity() { return quantity; }
    public DisposalReason getReason() { return reason; }
    public DisposalStatus getStatus() { return status; }
    public String getNotes() { return notes; }
    public String getSource() { return source; }
    public LocalDateTime getExecutedAt() { return executedAt; }
    public String getExecutedBy() { return executedBy; }
    public LocalDateTime getCancelledAt() { return cancelledAt; }
    public String getCancelledBy() { return cancelledBy; }

    public void setId(Long id) { this.id = id; }
    public void setDisposalNo(String disposalNo) { this.disposalNo = disposalNo; }
    public void setStockEntry(StockEntry stockEntry) { this.stockEntry = stockEntry; }
    public void setProduct(Product product) { this.product = product; }
    public void setQuantity(Integer quantity) { this.quantity = quantity; }
    public void setReason(DisposalReason reason) { this.reason = reason; }
    public void setStatus(DisposalStatus status) { this.status = status; }
    public void setNotes(String notes) { this.notes = notes; }
    public void setSource(String source) { this.source = source; }
    public void setExecutedAt(LocalDateTime executedAt) { this.executedAt = executedAt; }
    public void setExecutedBy(String executedBy) { this.executedBy = executedBy; }
    public void setCancelledAt(LocalDateTime cancelledAt) { this.cancelledAt = cancelledAt; }
    public void setCancelledBy(String cancelledBy) { this.cancelledBy = cancelledBy; }
}