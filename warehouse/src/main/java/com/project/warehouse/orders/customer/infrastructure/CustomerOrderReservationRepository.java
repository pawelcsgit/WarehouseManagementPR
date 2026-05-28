package com.project.warehouse.orders.customer.infrastructure;

import com.project.warehouse.orders.customer.domain.CustomerOrderReservation;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CustomerOrderReservationRepository extends JpaRepository<CustomerOrderReservation, Long> {
    List<CustomerOrderReservation> findByOrderIdOrderByIdAsc(Long orderId);
    List<CustomerOrderReservation> findByStockEntryIdOrderByCreatedAtAscIdAsc(Long stockEntryId);
    Optional<CustomerOrderReservation> findByOrderItemIdAndStockEntryId(Long orderItemId, Long stockEntryId);
    void deleteByOrderId(Long orderId);
}