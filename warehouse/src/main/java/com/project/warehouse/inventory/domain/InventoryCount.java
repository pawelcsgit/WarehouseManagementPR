package com.project.warehouse.inventory.domain;

import com.project.warehouse.shared.audit.AuditableEntity;
import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "inventory_counts", indexes = @Index(name = "idx_inventory_count_status", columnList = "status"))
public class InventoryCount extends AuditableEntity {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "count_no", nullable = false, unique = true, length = 80)
    private String countNo;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private InventoryCountStatus status = InventoryCountStatus.OPEN;
    @Column(name = "counted_at")
    private LocalDateTime countedAt;
    @Column(name = "approved_at")
    private LocalDateTime approvedAt;
    @OneToMany(mappedBy = "inventoryCount", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id asc")
    private List<InventoryCountItem> items = new ArrayList<>();
    public Long getId(){return id;} public String getCountNo(){return countNo;} public InventoryCountStatus getStatus(){return status;} public LocalDateTime getCountedAt(){return countedAt;} public LocalDateTime getApprovedAt(){return approvedAt;} public List<InventoryCountItem> getItems(){return items;}
    public void setId(Long id){this.id=id;} public void setCountNo(String countNo){this.countNo=countNo;} public void setStatus(InventoryCountStatus status){this.status=status;} public void setCountedAt(LocalDateTime countedAt){this.countedAt=countedAt;} public void setApprovedAt(LocalDateTime approvedAt){this.approvedAt=approvedAt;} public void addItem(InventoryCountItem item){items.add(item); item.setInventoryCount(this);}
}