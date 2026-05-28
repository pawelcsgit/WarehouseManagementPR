package com.project.warehouse.orders.purchase.infrastructure;

import com.project.warehouse.orders.purchase.domain.PurchaseOrder;
import com.project.warehouse.orders.purchase.domain.PurchaseOrderStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface PurchaseOrderRepository extends JpaRepository<PurchaseOrder, Long> {
    boolean existsByOrderNo(String orderNo);
    Optional<PurchaseOrder> findByOrderNo(String orderNo);

    @Query("""
            select po from PurchaseOrder po
            where (:supplierId is null or po.supplier.id = :supplierId)
              and (:status is null or po.status = :status)
            """)
    Page<PurchaseOrder> findByFilters(@Param("supplierId") Long supplierId,
                                      @Param("status") PurchaseOrderStatus status,
                                      Pageable pageable);
}