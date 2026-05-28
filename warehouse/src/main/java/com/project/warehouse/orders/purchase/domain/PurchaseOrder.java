package com.project.warehouse.orders.purchase.domain;

import com.project.warehouse.shared.audit.AuditableEntity;
import com.project.warehouse.catalog.supplier.domain.Supplier;
import jakarta.persistence.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "purchase_orders", indexes = {
        @Index(name = "idx_purchase_order_no", columnList = "order_no"),
        @Index(name = "idx_purchase_order_supplier", columnList = "supplier_id"),
        @Index(name = "idx_purchase_order_status", columnList = "status")
})
public class PurchaseOrder extends AuditableEntity {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "order_no", nullable = false, unique = true, length = 80)
    private String orderNo;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "supplier_id", nullable = false)
    private Supplier supplier;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private PurchaseOrderStatus status = PurchaseOrderStatus.DRAFT;
    @Column(name = "expected_date")
    private LocalDate expectedDate;
    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id asc")
    private List<PurchaseOrderItem> items = new ArrayList<>();

    public Long getId() { return id; }
    public String getOrderNo() { return orderNo; }
    public Supplier getSupplier() { return supplier; }
    public PurchaseOrderStatus getStatus() { return status; }
    public LocalDate getExpectedDate() { return expectedDate; }
    public List<PurchaseOrderItem> getItems() { return items; }
    public void setId(Long id) { this.id = id; }
    public void setOrderNo(String orderNo) { this.orderNo = orderNo; }
    public void setSupplier(Supplier supplier) { this.supplier = supplier; }
    public void setStatus(PurchaseOrderStatus status) { this.status = status; }
    public void setExpectedDate(LocalDate expectedDate) { this.expectedDate = expectedDate; }
    public void addItem(PurchaseOrderItem item) { items.add(item); item.setOrder(this); }
}