package com.project.warehouse.catalog.product.domain;

import com.project.warehouse.catalog.category.domain.Category;
import com.project.warehouse.shared.audit.AuditableEntity;
import jakarta.persistence.*;

@Entity
@Table(name = "products")
public class Product extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 200)
    private String name;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "category_id", nullable = false)
    private Category category;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private UnitType unit;

    @Column(nullable = false, unique = true, length = 64)
    private String barcode;

    @Column(name = "min_stock_level", nullable = false)
    private Integer minStockLevel = 0;

    @Column(nullable = false)
    private Boolean active = true;

    public Product() {
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public Category getCategory() {
        return category;
    }

    public UnitType getUnit() {
        return unit;
    }

    public String getBarcode() {
        return barcode;
    }

    public Integer getMinStockLevel() {
        return minStockLevel;
    }

    public Boolean getActive() {
        return active;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public void setName(String name) {
        this.name = name;
    }

    public void setCategory(Category category) {
        this.category = category;
    }

    public void setUnit(UnitType unit) {
        this.unit = unit;
    }

    public void setBarcode(String barcode) {
        this.barcode = barcode;
    }

    public void setMinStockLevel(Integer minStockLevel) {
        this.minStockLevel = minStockLevel;
    }

    public void setActive(Boolean active) {
        this.active = active;
    }

}
