package com.project.warehouse.orders.purchase.infrastructure;

import com.project.warehouse.orders.purchase.domain.PurchaseOrderItem;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PurchaseOrderItemRepository extends JpaRepository<PurchaseOrderItem, Long> {
}