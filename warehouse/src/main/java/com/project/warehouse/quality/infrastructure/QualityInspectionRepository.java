package com.project.warehouse.quality.infrastructure;

import com.project.warehouse.quality.domain.QualityInspection;
import com.project.warehouse.quality.domain.QualityInspectionStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface QualityInspectionRepository extends JpaRepository<QualityInspection, Long> {
    boolean existsByCustomerReturnId(Long customerReturnId);
    Optional<QualityInspection> findByCustomerReturnId(Long customerReturnId);
    Page<QualityInspection> findByStatus(QualityInspectionStatus status, Pageable pageable);
}