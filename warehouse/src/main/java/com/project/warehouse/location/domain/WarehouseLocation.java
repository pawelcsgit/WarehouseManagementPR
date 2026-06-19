package com.project.warehouse.location.domain;

import com.project.warehouse.shared.audit.AuditableEntity;
import jakarta.persistence.*;

@Entity
@Table(
        name = "warehouse_locations",
        indexes = {
                @Index(name = "idx_warehouse_location_code", columnList = "code"),
                @Index(name = "idx_warehouse_location_zone", columnList = "zone"),
                @Index(name = "idx_warehouse_location_type", columnList = "location_type"),
                @Index(name = "idx_warehouse_location_blocked", columnList = "blocked")
        }
)
public class WarehouseLocation extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 64)
    private String code;

    @Column(nullable = false, length = 150)
    private String name;

    @Column(length = 80)
    private String zone;

    @Enumerated(EnumType.STRING)
    @Column(name = "location_type", length = 30)
    private WarehouseLocationType type = WarehouseLocationType.BULK;

    @Column(length = 30)
    private String aisle;

    @Column(length = 30)
    private String rack;

    @Column(length = 30)
    private String shelf;

    @Column(length = 30)
    private String bin;

    @Column(name = "capacity_quantity")
    private Integer capacityQuantity;

    @Column(name = "width_cm")
    private Integer widthCm;

    @Column(name = "length_cm")
    private Integer lengthCm;

    @Column(nullable = false)
    private Boolean active = true;

    @Column
    private Boolean blocked = false;

    @Column(name = "blocked_reason", length = 255)
    private String blockedReason;

    public Long getId() { return id; }
    public String getCode() { return code; }
    public String getName() { return name; }
    public String getZone() { return zone; }
    public WarehouseLocationType getType() { return type; }
    public String getAisle() { return aisle; }
    public String getRack() { return rack; }
    public String getShelf() { return shelf; }
    public String getBin() { return bin; }
    public Integer getCapacityQuantity() { return capacityQuantity; }
    public Integer getWidthCm() { return widthCm; }
    public Integer getLengthCm() { return lengthCm; }
    public Boolean getActive() { return active; }
    public Boolean getBlocked() { return blocked; }
    public String getBlockedReason() { return blockedReason; }

    public void setId(Long id) { this.id = id; }
    public void setCode(String code) { this.code = code; }
    public void setName(String name) { this.name = name; }
    public void setZone(String zone) { this.zone = zone; }
    public void setType(WarehouseLocationType type) { this.type = type; }
    public void setAisle(String aisle) { this.aisle = aisle; }
    public void setRack(String rack) { this.rack = rack; }
    public void setShelf(String shelf) { this.shelf = shelf; }
    public void setBin(String bin) { this.bin = bin; }
    public void setCapacityQuantity(Integer capacityQuantity) { this.capacityQuantity = capacityQuantity; }
    public void setWidthCm(Integer widthCm) { this.widthCm = widthCm; }
    public void setLengthCm(Integer lengthCm) { this.lengthCm = lengthCm; }
    public void setActive(Boolean active) { this.active = active; }
    public void setBlocked(Boolean blocked) { this.blocked = blocked; }
    public void setBlockedReason(String blockedReason) { this.blockedReason = blockedReason; }
}
