package com.project.warehouse.orders.customer.infrastructure;

import com.project.warehouse.orders.customer.domain.CustomerOrder;
import com.project.warehouse.orders.customer.domain.CustomerOrderStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.Optional;

public interface CustomerOrderRepository extends JpaRepository<CustomerOrder, Long> {
    Optional<CustomerOrder> findByOrderNo(String orderNo);
    boolean existsByOrderNo(String orderNo);
    long countByStatusIn(Collection<CustomerOrderStatus> statuses);
}
