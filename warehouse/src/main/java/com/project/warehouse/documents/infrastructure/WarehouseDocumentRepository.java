package com.project.warehouse.documents.infrastructure;

import com.project.warehouse.documents.domain.WarehouseDocument;
import com.project.warehouse.documents.domain.WarehouseDocumentStatus;
import com.project.warehouse.documents.domain.WarehouseDocumentType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface WarehouseDocumentRepository extends JpaRepository<WarehouseDocument, Long> {
    boolean existsByDocumentNo(String documentNo);
    Optional<WarehouseDocument> findByDocumentNo(String documentNo);

    @Query("""
        select wd from WarehouseDocument wd
        where (:type is null or wd.type = :type)
          and (:status is null or wd.status = :status)
        """)
    Page<WarehouseDocument> findByFilters(@Param("type") WarehouseDocumentType type,
                                          @Param("status") WarehouseDocumentStatus status,
                                          Pageable pageable);
}