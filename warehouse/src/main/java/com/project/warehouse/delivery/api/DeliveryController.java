package com.project.warehouse.delivery.api;

import com.project.warehouse.delivery.application.DeliveryService;
import com.project.warehouse.delivery.application.DeliveryInvoiceExcelService;
import com.project.warehouse.delivery.dto.CreateDeliveryRequest;
import com.project.warehouse.delivery.dto.DeliveryResponse;
import com.project.warehouse.shared.security.SecurityExpressions;
import jakarta.validation.Valid;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@PreAuthorize(SecurityExpressions.OPERATOR)
@RestController
@RequestMapping("/api/deliveries")
public class DeliveryController {

    private static final String XLSX_MEDIA_TYPE = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";

    private final DeliveryService deliveryService;
    private final DeliveryInvoiceExcelService deliveryInvoiceExcelService;

    public DeliveryController(DeliveryService deliveryService,
                              DeliveryInvoiceExcelService deliveryInvoiceExcelService) {
        this.deliveryService = deliveryService;
        this.deliveryInvoiceExcelService = deliveryInvoiceExcelService;
    }

    @GetMapping
    public Page<DeliveryResponse> getAll(
            @ParameterObject @PageableDefault(size = 10, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return deliveryService.getAll(pageable);
    }

    @GetMapping("/{id}")
    public DeliveryResponse getById(@PathVariable Long id) {
        return deliveryService.getById(id);
    }

    @PostMapping
    public DeliveryResponse create(
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
            @Valid @RequestBody CreateDeliveryRequest request) {
        return deliveryService.create(request, idempotencyKey);
    }

    @GetMapping(value = "/{id}/invoice-excel", produces = XLSX_MEDIA_TYPE)
    public ResponseEntity<byte[]> invoiceExcel(@PathVariable Long id) {
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=delivery-invoice-" + id + ".xlsx")
                .contentType(MediaType.parseMediaType(XLSX_MEDIA_TYPE))
                .body(deliveryInvoiceExcelService.generateInvoiceExcel(id));
    }
}
