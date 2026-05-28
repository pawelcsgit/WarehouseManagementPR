package com.project.warehouse.alert.infrastructure;

import com.project.warehouse.alert.domain.AlertType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import com.project.warehouse.alert.domain.Alert;
import java.util.List;


public interface AlertRepository extends JpaRepository<Alert, Long> {
    List<Alert> findByAcknowledgedFalseOrderByCreatedAtDesc();
    List<Alert> findByAlertTypeAndAcknowledgedFalseOrderByCreatedAtDesc(AlertType alertType);

    @Query(
            value = """
                    select a from Alert a
                    left join a.stockEntry se
                    where a.acknowledged = false
                    order by case when a.alertType = :expiredType then 0 else 1 end,
                             se.expiryDate asc,
                             a.createdAt desc
                    """,
            countQuery = "select count(a) from Alert a where a.acknowledged = false"
    )
    Page<Alert> findActiveAlerts(@Param("expiredType") AlertType expiredType, Pageable pageable);

    Page<Alert> findByAlertTypeAndAcknowledgedFalseOrderByCreatedAtDesc(AlertType alertType, Pageable pageable);

    boolean existsByStockEntryIdAndAlertTypeAndAcknowledgedFalse(Long stockEntryId, AlertType alertType);
    boolean existsByProductIdAndAlertTypeAndAcknowledgedFalse(Long productId, AlertType alertType);
    long countByAcknowledgedFalse();
}
