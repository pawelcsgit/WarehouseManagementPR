package com.project.warehouse.orders.purchase.domain;

import com.project.warehouse.catalog.product.domain.Product;
import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name = "purchase_order_items")
public class PurchaseOrderItem {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "purchase_order_id", nullable = false)
    private PurchaseOrder order;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;
    @Column(name = "ordered_quantity", nullable = false)
    private Integer orderedQuantity;
    @Column(name = "received_quantity", nullable = false)
    private Integer receivedQuantity = 0;
    @Column(name = "unit_price", precision = 12, scale = 2)
    private BigDecimal unitPrice;

    public Long getId() { return id; }
    public PurchaseOrder getOrder() { return order; }
    public Product getProduct() { return product; }
    public Integer getOrderedQuantity() { return orderedQuantity; }
    public Integer getReceivedQuantity() { return receivedQuantity; }
    public BigDecimal getUnitPrice() { return unitPrice; }
    public void setId(Long id) { this.id = id; }
    public void setOrder(PurchaseOrder order) { this.order = order; }
    public void setProduct(Product product) { this.product = product; }
    public void setOrderedQuantity(Integer orderedQuantity) { this.orderedQuantity = orderedQuantity; }
    public void setReceivedQuantity(Integer receivedQuantity) { this.receivedQuantity = receivedQuantity; }
    public void setUnitPrice(BigDecimal unitPrice) { this.unitPrice = unitPrice; }
}