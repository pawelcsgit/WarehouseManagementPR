package com.project.warehouse.documents.api;

import com.project.warehouse.documents.dto.CreateWarehouseDocumentRequest;
import com.project.warehouse.documents.dto.WarehouseDocumentResponse;
import com.project.warehouse.documents.domain.WarehouseDocumentStatus;
import com.project.warehouse.documents.domain.WarehouseDocumentType;
import com.project.warehouse.documents.application.WarehouseDocumentService;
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
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import com.project.warehouse.shared.security.SecurityExpressions;
import org.springframework.security.access.prepost.PreAuthorize;

@PreAuthorize(SecurityExpressions.SPECIALIST)
@RestController
@RequestMapping("/api/warehouse-documents")
public class WarehouseDocumentController {

    private final WarehouseDocumentService warehouseDocumentService;

    public WarehouseDocumentController(WarehouseDocumentService warehouseDocumentService) {
        this.warehouseDocumentService = warehouseDocumentService;
    }

    @PostMapping
    public WarehouseDocumentResponse create(@Valid @RequestBody CreateWarehouseDocumentRequest request) {
        return warehouseDocumentService.create(request);
    }

    @GetMapping
    public Page<WarehouseDocumentResponse> getDocuments(
            @RequestParam(required = false) WarehouseDocumentType type,
            @RequestParam(required = false) WarehouseDocumentStatus status,
            @ParameterObject @PageableDefault(size = 10, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return warehouseDocumentService.getDocuments(type, status, pageable);
    }

    @GetMapping("/{id}")
    public WarehouseDocumentResponse getById(@PathVariable Long id) {
        return warehouseDocumentService.getById(id);
    }

    @PostMapping("/{id}/complete")
    public WarehouseDocumentResponse complete(@PathVariable Long id) {
        return warehouseDocumentService.complete(id);
    }

    @PatchMapping("/{id}/cancel")
    public WarehouseDocumentResponse cancel(@PathVariable Long id) {
        return warehouseDocumentService.cancel(id);
    }

    @GetMapping(value = "/{id}/pdf", produces = MediaType.APPLICATION_PDF_VALUE)
    public ResponseEntity<byte[]> pdf(@PathVariable Long id) {
        byte[] pdf = warehouseDocumentService.generatePdf(id);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=warehouse-document-" + id + ".pdf")
                .contentType(MediaType.APPLICATION_PDF)
                .body(pdf);
    }
}