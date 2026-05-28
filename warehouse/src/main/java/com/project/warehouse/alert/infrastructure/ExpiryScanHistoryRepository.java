package com.project.warehouse.alert.infrastructure;

import com.project.warehouse.admin.expiry.domain.ExpiryScanHistory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ExpiryScanHistoryRepository extends JpaRepository<ExpiryScanHistory, Long> {
    Page<ExpiryScanHistory> findAllByOrderByScannedAtDesc(Pageable pageable);
}
