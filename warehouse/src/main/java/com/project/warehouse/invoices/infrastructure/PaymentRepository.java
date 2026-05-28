package com.project.warehouse.invoices.infrastructure;

import com.project.warehouse.invoices.domain.Payment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PaymentRepository extends JpaRepository<Payment, Long> {
    List<Payment> findByInvoiceIdOrderByPaymentDateAscIdAsc(Long invoiceId);
}