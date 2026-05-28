package com.project.warehouse.alert.infrastructure;

import com.project.warehouse.alert.domain.AlertAcknowledgementHistory;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AlertAcknowledgementHistoryRepository extends JpaRepository<AlertAcknowledgementHistory, Long> {
    List<AlertAcknowledgementHistory> findByAlertIdOrderByAcknowledgedAtDesc(Long alertId);
}
