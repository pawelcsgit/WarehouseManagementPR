package com.project.warehouse.documents.infrastructure;

import com.project.warehouse.documents.domain.WarehouseDocumentItem;
import org.springframework.data.jpa.repository.JpaRepository;

public interface WarehouseDocumentItemRepository extends JpaRepository<WarehouseDocumentItem, Long> {
}