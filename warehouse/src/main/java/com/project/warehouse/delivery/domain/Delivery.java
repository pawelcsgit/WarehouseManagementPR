package com.project.warehouse.delivery.domain;

import com.project.warehouse.catalog.supplier.domain.Supplier;
import com.project.warehouse.shared.audit.AuditableEntity;
import jakarta.persistence.CascadeType;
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
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(
        name = "deliveries",
        indexes = {
                @Index(name = "idx_delivery_no", columnList = "delivery_no"),
                @Index(name = "idx_delivery_supplier", columnList = "supplier_id"),
                @Index(name = "idx_delivery_received_date", columnList = "received_date"),
                @Index(name = "idx_delivery_status", columnList = "status")
        }
)
public class Delivery extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "delivery_no", nullable = false, unique = true, length = 60)
    private String deliveryNo;

    @Column(name = "external_document_no", length = 80)
    private String externalDocumentNo;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "supplier_id")
    private Supplier supplier;

    @Column(name = "supplier_name", nullable = false, length = 180)
    private String supplierName;

    @Column(name = "supplier_tax_id", length = 32)
    private String supplierTaxId;

    @Column(name = "supplier_email", length = 180)
    private String supplierEmail;

    @Column(name = "supplier_phone", length = 40)
    private String supplierPhone;

    @Column(name = "received_date", nullable = false)
    private LocalDate receivedDate;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private DeliveryStatus status = DeliveryStatus.REGISTERED;

    @Column(length = 500)
    private String notes;

    @OneToMany(mappedBy = "delivery", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<DeliveryItem> items = new ArrayList<>();

    public Long getId() { return id; }
    public String getDeliveryNo() { return deliveryNo; }
    public String getExternalDocumentNo() { return externalDocumentNo; }
    public Supplier getSupplier() { return supplier; }
    public String getSupplierName() { return supplierName; }
    public String getSupplierTaxId() { return supplierTaxId; }
    public String getSupplierEmail() { return supplierEmail; }
    public String getSupplierPhone() { return supplierPhone; }
    public LocalDate getReceivedDate() { return receivedDate; }
    public DeliveryStatus getStatus() { return status; }
    public String getNotes() { return notes; }
    public List<DeliveryItem> getItems() { return items; }

    public void setId(Long id) { this.id = id; }
    public void setDeliveryNo(String deliveryNo) { this.deliveryNo = deliveryNo; }
    public void setExternalDocumentNo(String externalDocumentNo) { this.externalDocumentNo = externalDocumentNo; }
    public void setSupplier(Supplier supplier) { this.supplier = supplier; }
    public void setSupplierName(String supplierName) { this.supplierName = supplierName; }
    public void setSupplierTaxId(String supplierTaxId) { this.supplierTaxId = supplierTaxId; }
    public void setSupplierEmail(String supplierEmail) { this.supplierEmail = supplierEmail; }
    public void setSupplierPhone(String supplierPhone) { this.supplierPhone = supplierPhone; }
    public void setReceivedDate(LocalDate receivedDate) { this.receivedDate = receivedDate; }
    public void setStatus(DeliveryStatus status) { this.status = status; }
    public void setNotes(String notes) { this.notes = notes; }
    public void setItems(List<DeliveryItem> items) { this.items = items; }

    public void addItem(DeliveryItem item) {
        items.add(item);
        item.setDelivery(this);
    }
}
