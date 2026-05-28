package com.project.warehouse.invoices.infrastructure;

import com.project.warehouse.invoices.domain.InvoiceItem;
import org.springframework.data.jpa.repository.JpaRepository;

public interface InvoiceItemRepository extends JpaRepository<InvoiceItem, Long> {
}