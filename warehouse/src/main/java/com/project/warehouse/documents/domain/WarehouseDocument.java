package com.project.warehouse.documents.domain;

import com.project.warehouse.shared.audit.AuditableEntity;
import com.project.warehouse.location.domain.WarehouseLocation;
import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "warehouse_documents", indexes = {
        @Index(name = "idx_warehouse_document_no", columnList = "document_no"),
        @Index(name = "idx_warehouse_document_type_status", columnList = "document_type,status"),
        @Index(name = "idx_warehouse_document_created", columnList = "created_at")
})
public class WarehouseDocument extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "document_no", nullable = false, unique = true, length = 80)
    private String documentNo;

    @Enumerated(EnumType.STRING)
    @Column(name = "document_type", nullable = false, length = 10)
    private WarehouseDocumentType type;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private WarehouseDocumentStatus status = WarehouseDocumentStatus.DRAFT;

    @Column(name = "issued_at", nullable = false)
    private LocalDateTime issuedAt;

    @Column(name = "completed_at")
    private LocalDateTime completedAt;

    @Column(length = 180)
    private String counterparty;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "source_location_id")
    private WarehouseLocation sourceLocation;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "target_location_id")
    private WarehouseLocation targetLocation;

    @Column(length = 500)
    private String notes;

    @OneToMany(mappedBy = "document", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id asc")
    private List<WarehouseDocumentItem> items = new ArrayList<>();

    public Long getId() { return id; }
    public String getDocumentNo() { return documentNo; }
    public WarehouseDocumentType getType() { return type; }
    public WarehouseDocumentStatus getStatus() { return status; }
    public LocalDateTime getIssuedAt() { return issuedAt; }
    public LocalDateTime getCompletedAt() { return completedAt; }
    public String getCounterparty() { return counterparty; }
    public WarehouseLocation getSourceLocation() { return sourceLocation; }
    public WarehouseLocation getTargetLocation() { return targetLocation; }
    public String getNotes() { return notes; }
    public List<WarehouseDocumentItem> getItems() { return items; }

    public void setId(Long id) { this.id = id; }
    public void setDocumentNo(String documentNo) { this.documentNo = documentNo; }
    public void setType(WarehouseDocumentType type) { this.type = type; }
    public void setStatus(WarehouseDocumentStatus status) { this.status = status; }
    public void setIssuedAt(LocalDateTime issuedAt) { this.issuedAt = issuedAt; }
    public void setCompletedAt(LocalDateTime completedAt) { this.completedAt = completedAt; }
    public void setCounterparty(String counterparty) { this.counterparty = counterparty; }
    public void setSourceLocation(WarehouseLocation sourceLocation) { this.sourceLocation = sourceLocation; }
    public void setTargetLocation(WarehouseLocation targetLocation) { this.targetLocation = targetLocation; }
    public void setNotes(String notes) { this.notes = notes; }

    public void addItem(WarehouseDocumentItem item) {
        items.add(item);
        item.setDocument(this);
    }
}