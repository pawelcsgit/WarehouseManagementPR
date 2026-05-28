package com.project.warehouse.quality.domain;

import com.project.warehouse.shared.audit.AuditableEntity;
import com.project.warehouse.returns.domain.CustomerReturn;
import com.project.warehouse.stock.domain.StockEntry;
import jakarta.persistence.*;

import java.time.LocalDateTime;

@Entity
@Table(
        name = "quality_inspections",
        indexes = {
                @Index(name = "idx_quality_inspection_status", columnList = "status"),
                @Index(name = "idx_quality_inspection_return", columnList = "customer_return_id"),
                @Index(name = "idx_quality_inspection_stock_entry", columnList = "stock_entry_id")
        }
)
public class QualityInspection extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "customer_return_id", nullable = false, unique = true)
    private CustomerReturn customerReturn;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "stock_entry_id", nullable = false)
    private StockEntry stockEntry;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private QualityInspectionStatus status = QualityInspectionStatus.PENDING;

    @Column(length = 500)
    private String notes;

    @Column(name = "decision_at")
    private LocalDateTime decisionAt;

    @Column(name = "decision_by", length = 100)
    private String decisionBy;

    public Long getId() { return id; }
    public CustomerReturn getCustomerReturn() { return customerReturn; }
    public StockEntry getStockEntry() { return stockEntry; }
    public QualityInspectionStatus getStatus() { return status; }
    public String getNotes() { return notes; }
    public LocalDateTime getDecisionAt() { return decisionAt; }
    public String getDecisionBy() { return decisionBy; }

    public void setId(Long id) { this.id = id; }
    public void setCustomerReturn(CustomerReturn customerReturn) { this.customerReturn = customerReturn; }
    public void setStockEntry(StockEntry stockEntry) { this.stockEntry = stockEntry; }
    public void setStatus(QualityInspectionStatus status) { this.status = status; }
    public void setNotes(String notes) { this.notes = notes; }
    public void setDecisionAt(LocalDateTime decisionAt) { this.decisionAt = decisionAt; }
    public void setDecisionBy(String decisionBy) { this.decisionBy = decisionBy; }
}