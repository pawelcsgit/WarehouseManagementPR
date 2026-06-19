package com.project.warehouse.delivery.domain;

import com.project.warehouse.catalog.product.domain.Product;
import com.project.warehouse.shared.audit.AuditableEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(
        name = "delivery_items",
        indexes = {
                @Index(name = "idx_delivery_item_delivery", columnList = "delivery_id"),
                @Index(name = "idx_delivery_item_product", columnList = "product_id"),
                @Index(name = "idx_delivery_item_batch", columnList = "batch_no"),
                @Index(name = "idx_delivery_item_barcode", columnList = "barcode")
        }
)
public class DeliveryItem extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "delivery_id", nullable = false)
    private Delivery delivery;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "product_id")
    private Product product;

    @Column(name = "product_name", nullable = false, length = 200)
    private String productName;

    @Column(length = 13)
    private String barcode;

    @Column(name = "batch_no", nullable = false, length = 64)
    private String batchNo;

    @Column(nullable = false)
    private Integer quantity;

    @Column(name = "expiry_date")
    private LocalDate expiryDate;

    @Column(name = "purchase_price", precision = 12, scale = 2)
    private BigDecimal purchasePrice;

    public Long getId() { return id; }
    public Delivery getDelivery() { return delivery; }
    public Product getProduct() { return product; }
    public String getProductName() { return productName; }
    public String getBarcode() { return barcode; }
    public String getBatchNo() { return batchNo; }
    public Integer getQuantity() { return quantity; }
    public LocalDate getExpiryDate() { return expiryDate; }
    public BigDecimal getPurchasePrice() { return purchasePrice; }

    public void setId(Long id) { this.id = id; }
    public void setDelivery(Delivery delivery) { this.delivery = delivery; }
    public void setProduct(Product product) { this.product = product; }
    public void setProductName(String productName) { this.productName = productName; }
    public void setBarcode(String barcode) { this.barcode = barcode; }
    public void setBatchNo(String batchNo) { this.batchNo = batchNo; }
    public void setQuantity(Integer quantity) { this.quantity = quantity; }
    public void setExpiryDate(LocalDate expiryDate) { this.expiryDate = expiryDate; }
    public void setPurchasePrice(BigDecimal purchasePrice) { this.purchasePrice = purchasePrice; }
}
