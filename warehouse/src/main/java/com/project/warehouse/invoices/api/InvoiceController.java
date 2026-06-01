package com.project.warehouse.invoices.api;

import com.project.warehouse.invoices.dto.CreatePaymentRequest;
import com.project.warehouse.invoices.dto.InvoiceImportResultResponse;
import com.project.warehouse.invoices.dto.InvoiceResponse;
import com.project.warehouse.invoices.domain.InvoiceStatus;
import com.project.warehouse.invoices.application.InvoiceService;
import jakarta.validation.Valid;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import com.project.warehouse.shared.security.SecurityExpressions;
import org.springframework.security.access.prepost.PreAuthorize;

@PreAuthorize(SecurityExpressions.MANAGER)
@RestController
@RequestMapping("/api/invoices")
public class InvoiceController {

    private final InvoiceService invoiceService;

    public InvoiceController(InvoiceService invoiceService) {
        this.invoiceService = invoiceService;
    }

    @GetMapping
    public Page<InvoiceResponse> getInvoices(
            @RequestParam(required = false) Long supplierId,
            @RequestParam(required = false) InvoiceStatus status,
            @ParameterObject
            @PageableDefault(size = 10, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return invoiceService.getInvoices(supplierId, status, pageable);
    }

    @GetMapping("/{id}")
    public InvoiceResponse getById(@PathVariable Long id) {
        return invoiceService.getById(id);
    }

    @PostMapping(value = "/import", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public InvoiceImportResultResponse importInvoices(@RequestParam("file") MultipartFile file) {
        return invoiceService.importInvoices(file);
    }

    @PostMapping("/{id}/match-order/{orderId}")
    public InvoiceResponse matchOrder(@PathVariable Long id, @PathVariable Long orderId) {
        return invoiceService.matchOrder(id, orderId);
    }

    @PostMapping("/{id}/approve")
    public InvoiceResponse approve(@PathVariable Long id) {
        return invoiceService.approve(id);
    }

    @PostMapping("/{id}/reject")
    public InvoiceResponse reject(@PathVariable Long id) {
        return invoiceService.reject(id);
    }

    @PostMapping("/{id}/payments")
    public InvoiceResponse addPayment(@PathVariable Long id, @Valid @RequestBody CreatePaymentRequest request) {
        return invoiceService.addPayment(id, request);
    }

    @GetMapping(value = "/{id}/pdf", produces = MediaType.APPLICATION_PDF_VALUE)
    public ResponseEntity<byte[]> pdf(@PathVariable Long id) {
        byte[] pdf = invoiceService.generatePdf(id);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=invoice-" + id + ".pdf")
                .contentType(MediaType.APPLICATION_PDF)
                .body(pdf);
    }
}