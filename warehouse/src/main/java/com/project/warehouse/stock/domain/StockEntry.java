package com.project.warehouse.stock.domain;

import com.project.warehouse.catalog.product.domain.Product;
import com.project.warehouse.shared.audit.AuditableEntity;
import com.project.warehouse.catalog.supplier.domain.Supplier;
import com.project.warehouse.location.domain.WarehouseLocation;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(
        name = "stock_entries",
        uniqueConstraints = {
                @UniqueConstraint(name = "uk_stock_entry_product_batch", columnNames = {"product_id", "batch_no"})
        },
        indexes = {
                @Index(name = "idx_stock_entry_product_expiry", columnList = "product_id,expiry_date"),
                @Index(name = "idx_stock_entry_received_date", columnList = "received_date"),
                @Index(name = "idx_stock_entry_supplier", columnList = "supplier_id"),
                @Index(name = "idx_stock_entry_location", columnList = "location_id"),
                @Index(name = "idx_stock_entry_status", columnList = "status")
        }
)
public class StockEntry extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;

    @Column(name = "batch_no", length = 64)
    private String batchNo;

    @Column(name = "quantity_initial", nullable = false)
    private Integer quantityInitial;

    @Column(name = "quantity_current", nullable = false)
    private Integer quantityCurrent;

    @Column(name = "quantity_reserved")
    private Integer quantityReserved = 0;

    @Column(name = "expiry_date", nullable = false)
    private LocalDate expiryDate;

    @Column(name = "received_date", nullable = false)
    private LocalDate receivedDate;

    @Column(name = "supplier", length = 150)
    private String supplier;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "supplier_id")
    private Supplier supplierEntity;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "location_id")
    private WarehouseLocation location;

    @Enumerated(EnumType.STRING)
    @Column(length = 30)
    private BatchStatus status = BatchStatus.ACTIVE;

    @Column(name = "purchase_price", nullable = false, precision = 12, scale = 2)
    private BigDecimal purchasePrice;

    public StockEntry() {
    }

    public Long getId() { return id; }
    public Product getProduct() { return product; }
    public String getBatchNo() { return batchNo; }
    public Integer getQuantityInitial() { return quantityInitial; }
    public Integer getQuantityCurrent() { return quantityCurrent; }
    public Integer getQuantityReserved() { return quantityReserved; }

    public Integer getQuantityAvailable() {
        int current = quantityCurrent == null ? 0 : quantityCurrent;
        int reserved = quantityReserved == null ? 0 : quantityReserved;
        return Math.max(0, current - reserved);
    }

    public LocalDate getExpiryDate() { return expiryDate; }
    public LocalDate getReceivedDate() { return receivedDate; }
    public String getSupplier() { return supplier; }
    public Supplier getSupplierEntity() { return supplierEntity; }
    public WarehouseLocation getLocation() { return location; }
    public BatchStatus getStatus() { return status == null ? BatchStatus.ACTIVE : status; }
    public BigDecimal getPurchasePrice() { return purchasePrice; }

    public void setId(Long id) { this.id = id; }
    public void setProduct(Product product) { this.product = product; }
    public void setBatchNo(String batchNo) { this.batchNo = batchNo; }
    public void setQuantityInitial(Integer quantityInitial) { this.quantityInitial = quantityInitial; }
    public void setQuantityCurrent(Integer quantityCurrent) { this.quantityCurrent = quantityCurrent; }
    public void setQuantityReserved(Integer quantityReserved) { this.quantityReserved = quantityReserved; }
    public void setExpiryDate(LocalDate expiryDate) { this.expiryDate = expiryDate; }
    public void setReceivedDate(LocalDate receivedDate) { this.receivedDate = receivedDate; }
    public void setSupplier(String supplier) { this.supplier = supplier; }
    public void setSupplierEntity(Supplier supplierEntity) { this.supplierEntity = supplierEntity; }
    public void setLocation(WarehouseLocation location) { this.location = location; }
    public void setStatus(BatchStatus status) { this.status = status; }
    public void setPurchasePrice(BigDecimal purchasePrice) { this.purchasePrice = purchasePrice; }
}