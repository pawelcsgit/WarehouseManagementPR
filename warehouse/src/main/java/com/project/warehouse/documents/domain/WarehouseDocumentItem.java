package com.project.warehouse.documents.domain;

import com.project.warehouse.catalog.product.domain.Product;
import com.project.warehouse.location.domain.WarehouseLocation;
import com.project.warehouse.stock.domain.StockEntry;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "warehouse_document_items", indexes = {
        @Index(name = "idx_warehouse_document_item_document", columnList = "document_id"),
        @Index(name = "idx_warehouse_document_item_product", columnList = "product_id"),
        @Index(name = "idx_warehouse_document_item_stock_entry", columnList = "stock_entry_id")
})
public class WarehouseDocumentItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "document_id", nullable = false)
    private WarehouseDocument document;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "stock_entry_id")
    private StockEntry stockEntry;

    @Column(name = "barcode", length = 64)
    private String barcode;

    @Column(name = "batch_no", length = 64)
    private String batchNo;

    @Column(nullable = false)
    private Integer quantity;

    @Column(name = "expiry_date")
    private LocalDate expiryDate;

    @Column(name = "purchase_price", precision = 12, scale = 2)
    private BigDecimal purchasePrice;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "source_location_id")
    private WarehouseLocation sourceLocation;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "target_location_id")
    private WarehouseLocation targetLocation;

    public Long getId() { return id; }
    public WarehouseDocument getDocument() { return document; }
    public Product getProduct() { return product; }
    public StockEntry getStockEntry() { return stockEntry; }
    public String getBarcode() { return barcode; }
    public String getBatchNo() { return batchNo; }
    public Integer getQuantity() { return quantity; }
    public LocalDate getExpiryDate() { return expiryDate; }
    public BigDecimal getPurchasePrice() { return purchasePrice; }
    public WarehouseLocation getSourceLocation() { return sourceLocation; }
    public WarehouseLocation getTargetLocation() { return targetLocation; }

    public void setId(Long id) { this.id = id; }
    public void setDocument(WarehouseDocument document) { this.document = document; }
    public void setProduct(Product product) { this.product = product; }
    public void setStockEntry(StockEntry stockEntry) { this.stockEntry = stockEntry; }
    public void setBarcode(String barcode) { this.barcode = barcode; }
    public void setBatchNo(String batchNo) { this.batchNo = batchNo; }
    public void setQuantity(Integer quantity) { this.quantity = quantity; }
    public void setExpiryDate(LocalDate expiryDate) { this.expiryDate = expiryDate; }
    public void setPurchasePrice(BigDecimal purchasePrice) { this.purchasePrice = purchasePrice; }
    public void setSourceLocation(WarehouseLocation sourceLocation) { this.sourceLocation = sourceLocation; }
    public void setTargetLocation(WarehouseLocation targetLocation) { this.targetLocation = targetLocation; }
}