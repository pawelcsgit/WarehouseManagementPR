package com.project.warehouse.delivery.infrastructure;

import com.project.warehouse.delivery.domain.Delivery;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DeliveryRepository extends JpaRepository<Delivery, Long> {
    boolean existsByDeliveryNo(String deliveryNo);
}
