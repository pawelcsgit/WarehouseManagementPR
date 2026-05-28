package com.project.warehouse.inventory.infrastructure;

import com.project.warehouse.inventory.domain.InventoryCount;
import org.springframework.data.jpa.repository.JpaRepository;

public interface InventoryCountRepository extends JpaRepository<InventoryCount, Long> {
    boolean existsByCountNo(String countNo);
}