package com.project.warehouse.tasks.putaway.domain;

import com.project.warehouse.catalog.product.domain.Product;
import com.project.warehouse.shared.audit.AuditableEntity;
import com.project.warehouse.location.domain.WarehouseLocation;
import com.project.warehouse.stock.domain.StockEntry;
import jakarta.persistence.*;

import java.time.LocalDateTime;

@Entity
@Table(
        name = "putaway_tasks",
        indexes = {
                @Index(name = "idx_putaway_task_no", columnList = "task_no"),
                @Index(name = "idx_putaway_task_status", columnList = "status"),
                @Index(name = "idx_putaway_task_stock_entry", columnList = "stock_entry_id"),
                @Index(name = "idx_putaway_task_target_location", columnList = "target_location_id")
        }
)
public class PutawayTask extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "task_no", nullable = false, unique = true, length = 64)
    private String taskNo;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "stock_entry_id", nullable = false)
    private StockEntry stockEntry;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "target_location_id")
    private WarehouseLocation targetLocation;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private PutawayTaskStatus status = PutawayTaskStatus.OPEN;

    @Column(nullable = false)
    private Integer quantity;

    @Column(length = 120)
    private String assignedTo;

    @Column(name = "completed_at")
    private LocalDateTime completedAt;

    @Column(name = "completed_by", length = 120)
    private String completedBy;

    @Column(length = 500)
    private String notes;

    public Long getId() { return id; }
    public String getTaskNo() { return taskNo; }
    public StockEntry getStockEntry() { return stockEntry; }
    public Product getProduct() { return product; }
    public WarehouseLocation getTargetLocation() { return targetLocation; }
    public PutawayTaskStatus getStatus() { return status; }
    public Integer getQuantity() { return quantity; }
    public String getAssignedTo() { return assignedTo; }
    public LocalDateTime getCompletedAt() { return completedAt; }
    public String getCompletedBy() { return completedBy; }
    public String getNotes() { return notes; }

    public void setId(Long id) { this.id = id; }
    public void setTaskNo(String taskNo) { this.taskNo = taskNo; }
    public void setStockEntry(StockEntry stockEntry) { this.stockEntry = stockEntry; }
    public void setProduct(Product product) { this.product = product; }
    public void setTargetLocation(WarehouseLocation targetLocation) { this.targetLocation = targetLocation; }
    public void setStatus(PutawayTaskStatus status) { this.status = status; }
    public void setQuantity(Integer quantity) { this.quantity = quantity; }
    public void setAssignedTo(String assignedTo) { this.assignedTo = assignedTo; }
    public void setCompletedAt(LocalDateTime completedAt) { this.completedAt = completedAt; }
    public void setCompletedBy(String completedBy) { this.completedBy = completedBy; }
    public void setNotes(String notes) { this.notes = notes; }
}