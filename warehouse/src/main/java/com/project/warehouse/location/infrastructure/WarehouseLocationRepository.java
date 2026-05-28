package com.project.warehouse.location.infrastructure;

import com.project.warehouse.location.domain.WarehouseLocation;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface WarehouseLocationRepository extends JpaRepository<WarehouseLocation, Long> {
    boolean existsByCodeIgnoreCase(String code);
    Optional<WarehouseLocation> findByCodeIgnoreCase(String code);
}