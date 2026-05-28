package com.project.warehouse.tasks.picking.domain;

import com.project.warehouse.catalog.product.domain.Product;
import com.project.warehouse.shared.audit.AuditableEntity;
import com.project.warehouse.location.domain.WarehouseLocation;
import com.project.warehouse.orders.customer.domain.CustomerOrder;
import com.project.warehouse.orders.customer.domain.CustomerOrderItem;
import com.project.warehouse.stock.domain.StockEntry;
import jakarta.persistence.*;

import java.time.LocalDateTime;

@Entity
@Table(
        name = "pick_tasks",
        indexes = {
                @Index(name = "idx_pick_task_no", columnList = "task_no"),
                @Index(name = "idx_pick_task_order", columnList = "order_id"),
                @Index(name = "idx_pick_task_status", columnList = "status"),
                @Index(name = "idx_pick_task_stock_entry", columnList = "stock_entry_id"),
                @Index(name = "idx_pick_task_source_location", columnList = "source_location_id")
        }
)
public class PickTask extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "task_no", nullable = false, unique = true, length = 64)
    private String taskNo;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "order_id", nullable = false)
    private CustomerOrder order;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "order_item_id", nullable = false)
    private CustomerOrderItem orderItem;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "stock_entry_id", nullable = false)
    private StockEntry stockEntry;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "source_location_id")
    private WarehouseLocation sourceLocation;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private PickTaskStatus status = PickTaskStatus.OPEN;

    @Column(name = "quantity_requested", nullable = false)
    private Integer quantityRequested;

    @Column(name = "quantity_picked", nullable = false)
    private Integer quantityPicked = 0;

    @Column(length = 120)
    private String assignedTo;

    @Column(name = "picked_at")
    private LocalDateTime pickedAt;

    @Column(name = "picked_by", length = 120)
    private String pickedBy;

    @Column(name = "shortage_reason", length = 255)
    private String shortageReason;

    public Long getId() { return id; }
    public String getTaskNo() { return taskNo; }
    public CustomerOrder getOrder() { return order; }
    public CustomerOrderItem getOrderItem() { return orderItem; }
    public StockEntry getStockEntry() { return stockEntry; }
    public Product getProduct() { return product; }
    public WarehouseLocation getSourceLocation() { return sourceLocation; }
    public PickTaskStatus getStatus() { return status; }
    public Integer getQuantityRequested() { return quantityRequested; }
    public Integer getQuantityPicked() { return quantityPicked; }
    public String getAssignedTo() { return assignedTo; }
    public LocalDateTime getPickedAt() { return pickedAt; }
    public String getPickedBy() { return pickedBy; }
    public String getShortageReason() { return shortageReason; }

    public void setId(Long id) { this.id = id; }
    public void setTaskNo(String taskNo) { this.taskNo = taskNo; }
    public void setOrder(CustomerOrder order) { this.order = order; }
    public void setOrderItem(CustomerOrderItem orderItem) { this.orderItem = orderItem; }
    public void setStockEntry(StockEntry stockEntry) { this.stockEntry = stockEntry; }
    public void setProduct(Product product) { this.product = product; }
    public void setSourceLocation(WarehouseLocation sourceLocation) { this.sourceLocation = sourceLocation; }
    public void setStatus(PickTaskStatus status) { this.status = status; }
    public void setQuantityRequested(Integer quantityRequested) { this.quantityRequested = quantityRequested; }
    public void setQuantityPicked(Integer quantityPicked) { this.quantityPicked = quantityPicked; }
    public void setAssignedTo(String assignedTo) { this.assignedTo = assignedTo; }
    public void setPickedAt(LocalDateTime pickedAt) { this.pickedAt = pickedAt; }
    public void setPickedBy(String pickedBy) { this.pickedBy = pickedBy; }
    public void setShortageReason(String shortageReason) { this.shortageReason = shortageReason; }
}