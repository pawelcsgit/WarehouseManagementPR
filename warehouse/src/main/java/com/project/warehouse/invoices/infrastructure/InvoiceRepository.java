package com.project.warehouse.invoices.infrastructure;

import com.project.warehouse.invoices.domain.Invoice;
import com.project.warehouse.invoices.domain.InvoiceStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface InvoiceRepository extends JpaRepository<Invoice, Long> {
    boolean existsByInvoiceNo(String invoiceNo);
    Optional<Invoice> findByInvoiceNo(String invoiceNo);

    @Query("""
            select i from Invoice i
            where (:supplierId is null or i.supplier.id = :supplierId)
              and (:status is null or i.status = :status)
            """)
    Page<Invoice> findByFilters(@Param("supplierId") Long supplierId,
                                @Param("status") InvoiceStatus status,
                                Pageable pageable);
}