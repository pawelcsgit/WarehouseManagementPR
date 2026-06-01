package com.project.warehouse.alert.infrastructure;

import com.project.warehouse.alert.domain.Alert;
import com.project.warehouse.alert.domain.AlertType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AlertRepository extends JpaRepository<Alert, Long> {
    List<Alert> findByAcknowledgedFalseOrderByCreatedAtDesc();
    Page<Alert> findByAcknowledgedFalse(Pageable pageable);

    List<Alert> findByAlertTypeAndAcknowledgedFalseOrderByCreatedAtDesc(AlertType alertType);
    Page<Alert> findByAlertTypeAndAcknowledgedFalse(AlertType alertType, Pageable pageable);

    boolean existsByStockEntryIdAndAlertTypeAndAcknowledgedFalse(Long stockEntryId, AlertType alertType);
    boolean existsByProductIdAndAlertTypeAndAcknowledgedFalse(Long productId, AlertType alertType);
    long countByAcknowledgedFalse();
}