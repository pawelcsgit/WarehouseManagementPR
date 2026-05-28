package com.project.warehouse.orders.customer.infrastructure;

import com.project.warehouse.orders.customer.domain.CustomerOrderStatusHistory;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CustomerOrderStatusHistoryRepository extends JpaRepository<CustomerOrderStatusHistory, Long> {
    List<CustomerOrderStatusHistory> findByOrderIdOrderByChangedAtDesc(Long orderId);
}
