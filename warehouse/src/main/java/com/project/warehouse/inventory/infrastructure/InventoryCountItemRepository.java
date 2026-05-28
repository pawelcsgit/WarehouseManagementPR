package com.project.warehouse.inventory.infrastructure;

import com.project.warehouse.inventory.domain.InventoryCountItem;
import org.springframework.data.jpa.repository.JpaRepository;

public interface InventoryCountItemRepository extends JpaRepository<InventoryCountItem, Long> {
}