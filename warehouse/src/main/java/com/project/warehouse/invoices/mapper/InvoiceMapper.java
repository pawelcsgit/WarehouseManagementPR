package com.project.warehouse.invoices.mapper;

import com.project.warehouse.invoices.dto.InvoiceItemResponse;
import com.project.warehouse.invoices.dto.InvoiceResponse;
import com.project.warehouse.invoices.dto.PaymentResponse;
import com.project.warehouse.orders.customer.domain.CustomerOrder;
import com.project.warehouse.invoices.domain.Invoice;
import com.project.warehouse.invoices.domain.InvoiceItem;
import com.project.warehouse.invoices.domain.Payment;
import com.project.warehouse.catalog.supplier.domain.Supplier;

import java.math.BigDecimal;

public final class InvoiceMapper {

    private InvoiceMapper() {
    }

    public static InvoiceResponse toResponse(Invoice invoice) {
        CustomerOrder order = invoice.getOrder();
        Supplier supplier = invoice.getSupplier();
        BigDecimal paidAmount = invoice.getPayments().stream()
                .map(Payment::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal outstandingAmount = invoice.getTotalGross().subtract(paidAmount).max(BigDecimal.ZERO);

        return new InvoiceResponse(
                invoice.getId(),
                invoice.getInvoiceNo(),
                order == null ? null : order.getId(),
                order == null ? invoice.getSourceOrderNo() : order.getOrderNo(),
                supplier == null ? null : supplier.getId(),
                supplier == null ? invoice.getSellerName() : supplier.getName(),
                invoice.getStatus(),
                invoice.getSourceOrderNo(),
                invoice.getIssueDate(),
                invoice.getDueDate(),
                invoice.getSellerName(),
                invoice.getSellerTaxId(),
                invoice.getBuyerName(),
                invoice.getBuyerTaxId(),
                invoice.getTotalNet(),
                invoice.getTotalVat(),
                invoice.getTotalGross(),
                paidAmount,
                outstandingAmount,
                invoice.getSourceFilename(),
                invoice.getItems().stream().map(InvoiceMapper::toItemResponse).toList(),
                invoice.getPayments().stream().map(InvoiceMapper::toPaymentResponse).toList(),
                invoice.getCreatedAt(),
                invoice.getCreatedBy(),
                invoice.getUpdatedAt(),
                invoice.getUpdatedBy()
        );
    }

    private static InvoiceItemResponse toItemResponse(InvoiceItem item) {
        return new InvoiceItemResponse(
                item.getId(),
                item.getProductName(),
                item.getQuantity(),
                item.getUnitPriceNet(),
                item.getVatRate(),
                item.getLineNet(),
                item.getLineVat(),
                item.getLineGross()
        );
    }

    private static PaymentResponse toPaymentResponse(Payment payment) {
        return new PaymentResponse(
                payment.getId(),
                payment.getPaymentDate(),
                payment.getAmount(),
                payment.getMethod(),
                payment.getReference()
        );
    }
}