package com.project.warehouse.inventory.domain;

import com.project.warehouse.stock.domain.StockEntry;
import jakarta.persistence.*;

@Entity
@Table(name = "inventory_count_items")
public class InventoryCountItem {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "inventory_count_id", nullable = false)
    private InventoryCount inventoryCount;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "stock_entry_id", nullable = false)
    private StockEntry stockEntry;
    @Column(name = "system_quantity", nullable = false)
    private Integer systemQuantity;
    @Column(name = "counted_quantity")
    private Integer countedQuantity;
    public Long getId(){return id;} public InventoryCount getInventoryCount(){return inventoryCount;} public StockEntry getStockEntry(){return stockEntry;} public Integer getSystemQuantity(){return systemQuantity;} public Integer getCountedQuantity(){return countedQuantity;} public Integer getDifference(){return countedQuantity == null ? null : countedQuantity - systemQuantity;}
    public void setId(Long id){this.id=id;} public void setInventoryCount(InventoryCount inventoryCount){this.inventoryCount=inventoryCount;} public void setStockEntry(StockEntry stockEntry){this.stockEntry=stockEntry;} public void setSystemQuantity(Integer systemQuantity){this.systemQuantity=systemQuantity;} public void setCountedQuantity(Integer countedQuantity){this.countedQuantity=countedQuantity;}
}