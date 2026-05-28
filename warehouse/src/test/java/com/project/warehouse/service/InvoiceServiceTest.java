package com.project.warehouse.service;

import com.project.warehouse.invoices.application.InvoiceService;
import com.project.warehouse.invoices.dto.CreatePaymentRequest;
import com.project.warehouse.invoices.dto.InvoiceImportResultResponse;
import com.project.warehouse.invoices.dto.InvoiceResponse;
import com.project.warehouse.shared.exception.BadRequestException;
import com.project.warehouse.orders.customer.domain.CustomerOrder;
import com.project.warehouse.invoices.domain.Invoice;
import com.project.warehouse.invoices.domain.InvoiceStatus;
import com.project.warehouse.invoices.domain.Payment;
import com.project.warehouse.invoices.domain.PaymentMethod;
import com.project.warehouse.catalog.supplier.domain.Supplier;
import com.project.warehouse.orders.customer.infrastructure.CustomerOrderRepository;
import com.project.warehouse.invoices.infrastructure.InvoiceRepository;
import com.project.warehouse.invoices.infrastructure.PaymentRepository;
import com.project.warehouse.catalog.supplier.infrastructure.SupplierRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class InvoiceServiceTest {

    @Mock
    private InvoiceRepository invoiceRepository;

    @Mock
    private CustomerOrderRepository orderRepository;

    @Mock
    private SupplierRepository supplierRepository;

    @Mock
    private PaymentRepository paymentRepository;

    @InjectMocks
    private InvoiceService invoiceService;

    @Test
    void importInvoices_shouldCreateInvoiceWithItemsTotalsSupplierAndMatchedOrder() {
        MockMultipartFile file = csvFile("""
                invoiceNo,orderNo,issueDate,dueDate,sellerName,sellerTaxId,buyerName,buyerTaxId,productName,quantity,unitPriceNet,vatRate
                FV/2026/001,ORD-1,2026-05-12,2026-05-26,Warehouse Sp. z o.o.,1234567890,Sklep Centrum,9876543210,Mleko 3.2%,10,3.50,23
                FV/2026/001,ORD-1,2026-05-12,2026-05-26,Warehouse Sp. z o.o.,1234567890,Sklep Centrum,9876543210,Ser zolty,5,12.00,23
                """);
        CustomerOrder order = order(7L, "ORD-1");
        Supplier supplier = supplier(3L, "Warehouse Sp. z o.o.", "1234567890");

        when(invoiceRepository.existsByInvoiceNo("FV/2026/001")).thenReturn(false);
        when(orderRepository.findByOrderNo("ORD-1")).thenReturn(Optional.of(order));
        when(supplierRepository.findByTaxId("1234567890")).thenReturn(Optional.empty());
        when(supplierRepository.findByNameIgnoreCase("Warehouse Sp. z o.o.")).thenReturn(Optional.empty());
        when(supplierRepository.save(any(Supplier.class))).thenReturn(supplier);
        when(invoiceRepository.save(any(Invoice.class))).thenAnswer(invocation -> {
            Invoice invoice = invocation.getArgument(0);
            invoice.setId(11L);
            return invoice;
        });

        InvoiceImportResultResponse result = invoiceService.importInvoices(file);

        assertEquals(1, result.imported());
        assertEquals(0, result.skipped());
        assertEquals(2, result.rowsRead());

        ArgumentCaptor<Invoice> invoiceCaptor = ArgumentCaptor.forClass(Invoice.class);
        verify(invoiceRepository).save(invoiceCaptor.capture());
        Invoice saved = invoiceCaptor.getValue();
        assertEquals("FV/2026/001", saved.getInvoiceNo());
        assertEquals(InvoiceStatus.MATCHED, saved.getStatus());
        assertEquals(order, saved.getOrder());
        assertEquals(supplier, saved.getSupplier());
        assertEquals(2, saved.getItems().size());
        assertEquals(new BigDecimal("95.00"), saved.getTotalNet());
        assertEquals(new BigDecimal("21.85"), saved.getTotalVat());
        assertEquals(new BigDecimal("116.85"), saved.getTotalGross());
    }

    @Test
    void importInvoices_shouldSkipDuplicateInvoiceNo() {
        MockMultipartFile file = csvFile("""
                invoiceNo,orderNo,issueDate,dueDate,sellerName,sellerTaxId,buyerName,buyerTaxId,productName,quantity,unitPriceNet,vatRate
                FV/2026/001,,2026-05-12,,Seller,,Buyer,,Mleko,1,3.50,23
                """);
        when(invoiceRepository.existsByInvoiceNo("FV/2026/001")).thenReturn(true);

        InvoiceImportResultResponse result = invoiceService.importInvoices(file);

        assertEquals(0, result.imported());
        assertEquals(1, result.skipped());
        assertEquals(1, result.rowsRead());
        verify(invoiceRepository, never()).save(any(Invoice.class));
    }

    @Test
    void matchOrder_shouldSetOrderAndMatchedStatus() {
        Invoice invoice = invoice(1L, InvoiceStatus.IMPORTED, new BigDecimal("100.00"));
        CustomerOrder order = order(9L, "ORD-9");
        when(invoiceRepository.findById(1L)).thenReturn(Optional.of(invoice));
        when(orderRepository.findById(9L)).thenReturn(Optional.of(order));

        InvoiceResponse result = invoiceService.matchOrder(1L, 9L);

        assertEquals(InvoiceStatus.MATCHED, result.status());
        assertEquals(9L, result.orderId());
        assertEquals("ORD-9", result.orderNo());
    }

    @Test
    void addPayment_shouldMarkPartiallyPaidWhenAmountIsLowerThanGross() {
        Invoice invoice = invoice(1L, InvoiceStatus.APPROVED, new BigDecimal("100.00"));
        when(invoiceRepository.findById(1L)).thenReturn(Optional.of(invoice));

        InvoiceResponse result = invoiceService.addPayment(1L,
                new CreatePaymentRequest(LocalDate.of(2026, 5, 20), new BigDecimal("40.00"), PaymentMethod.BANK_TRANSFER, "TR-1"));

        assertEquals(InvoiceStatus.PARTIALLY_PAID, result.status());
        assertEquals(new BigDecimal("40.00"), result.paidAmount());
        assertEquals(new BigDecimal("60.00"), result.outstandingAmount());
        verify(paymentRepository).save(any(Payment.class));
    }

    @Test
    void addPayment_shouldMarkPaidWhenAmountCoversGross() {
        Invoice invoice = invoice(1L, InvoiceStatus.APPROVED, new BigDecimal("100.00"));
        when(invoiceRepository.findById(1L)).thenReturn(Optional.of(invoice));

        InvoiceResponse result = invoiceService.addPayment(1L,
                new CreatePaymentRequest(LocalDate.of(2026, 5, 20), new BigDecimal("100.00"), PaymentMethod.CASH, null));

        assertEquals(InvoiceStatus.PAID, result.status());
        assertEquals(BigDecimal.ZERO.setScale(2), result.outstandingAmount());
    }

    @Test
    void reject_shouldThrowWhenInvoiceHasPayments() {
        Invoice invoice = invoice(1L, InvoiceStatus.PARTIALLY_PAID, new BigDecimal("100.00"));
        Payment payment = new Payment();
        payment.setAmount(new BigDecimal("10.00"));
        payment.setPaymentDate(LocalDate.of(2026, 5, 20));
        payment.setMethod(PaymentMethod.CARD);
        invoice.addPayment(payment);
        when(invoiceRepository.findById(1L)).thenReturn(Optional.of(invoice));

        assertThrows(BadRequestException.class, () -> invoiceService.reject(1L));
    }

    @Test
    void generatePdf_shouldReturnPdfBytes() {
        Invoice invoice = invoice(1L, InvoiceStatus.APPROVED, new BigDecimal("100.00"));
        when(invoiceRepository.findById(1L)).thenReturn(Optional.of(invoice));

        byte[] pdf = invoiceService.generatePdf(1L);

        assertTrue(pdf.length > 20);
        assertTrue(new String(pdf, 0, 8, StandardCharsets.ISO_8859_1).startsWith("%PDF-1."));
    }

    private MockMultipartFile csvFile(String content) {
        return new MockMultipartFile("file", "invoices.csv", "text/csv", content.getBytes(StandardCharsets.UTF_8));
    }

    private Invoice invoice(Long id, InvoiceStatus status, BigDecimal gross) {
        Invoice invoice = new Invoice();
        invoice.setId(id);
        invoice.setInvoiceNo("FV/1");
        invoice.setStatus(status);
        invoice.setIssueDate(LocalDate.of(2026, 5, 12));
        invoice.setSellerName("Seller");
        invoice.setBuyerName("Buyer");
        invoice.setTotalNet(gross);
        invoice.setTotalVat(BigDecimal.ZERO.setScale(2));
        invoice.setTotalGross(gross);
        return invoice;
    }

    private CustomerOrder order(Long id, String orderNo) {
        CustomerOrder order = new CustomerOrder();
        order.setId(id);
        order.setOrderNo(orderNo);
        order.setCustomerName("Customer");
        return order;
    }

    private Supplier supplier(Long id, String name, String taxId) {
        Supplier supplier = new Supplier();
        supplier.setId(id);
        supplier.setName(name);
        supplier.setTaxId(taxId);
        supplier.setActive(true);
        return supplier;
    }
}