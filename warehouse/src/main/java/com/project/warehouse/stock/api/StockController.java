package com.project.warehouse.stock.api;

import com.project.warehouse.stock.dto.DisposeStockEntryRequest;
import com.project.warehouse.stock.dto.IssueStockRequest;
import com.project.warehouse.stock.dto.IssueStockByBarcodeRequest;
import com.project.warehouse.stock.dto.IssueStockByBatchRequest;
import com.project.warehouse.stock.dto.IssueStockResponse;
import com.project.warehouse.stock.dto.ReceiveStockRequest;
import com.project.warehouse.stock.dto.ReceiveStockByBarcodeRequest;
import com.project.warehouse.stock.dto.ReceiveStockExcelImportResultResponse;
import com.project.warehouse.stock.dto.StockEntryResponse;
import com.project.warehouse.stock.dto.StockEntryTimelineEventResponse;
import com.project.warehouse.stock.dto.StockMovementResponse;
import com.project.warehouse.stock.dto.MoveStockEntryLocationRequest;
import com.project.warehouse.stock.application.StockExcelReceiveService;
import com.project.warehouse.stock.domain.BatchStatus;
import com.project.warehouse.stock.domain.MovementType;
import com.project.warehouse.stock.application.StockReceiveTemplateService;
import com.project.warehouse.stock.application.StockService;
import org.springdoc.core.annotations.ParameterObject;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.data.web.SortDefault;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;
import java.util.List;
import com.project.warehouse.shared.security.SecurityExpressions;
import org.springframework.security.access.prepost.PreAuthorize;

@RestController
@RequestMapping("/api/stock")
public class StockController {

    private static final String XLSX_MEDIA_TYPE = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";

    private final StockService stockService;
    private final StockExcelReceiveService stockExcelReceiveService;
    private final StockReceiveTemplateService stockReceiveTemplateService;

    public StockController(StockService stockService,
                           StockExcelReceiveService stockExcelReceiveService,
                           StockReceiveTemplateService stockReceiveTemplateService) {
        this.stockService = stockService;
        this.stockExcelReceiveService = stockExcelReceiveService;
        this.stockReceiveTemplateService = stockReceiveTemplateService;
    }

    @PostMapping("/receive")
    @PreAuthorize(SecurityExpressions.OPERATOR)
    public StockEntryResponse receive(@Valid @RequestBody ReceiveStockRequest request) {
        return stockService.receive(request);
    }

    @PostMapping("/receive/by-barcode")
    @PreAuthorize(SecurityExpressions.OPERATOR)
    public StockEntryResponse receiveByBarcode(@Valid @RequestBody ReceiveStockByBarcodeRequest request) {
        return stockService.receiveByBarcode(request);
    }

    @PostMapping(value = "/receive/excel", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize(SecurityExpressions.OPERATOR)
    public ReceiveStockExcelImportResultResponse receiveExcel(
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
            @RequestParam("file") MultipartFile file) {
        return stockExcelReceiveService.importDeliveries(file, idempotencyKey);
    }

    @GetMapping(value = "/receive/template", produces = XLSX_MEDIA_TYPE)
    @PreAuthorize(SecurityExpressions.OPERATOR)
    public ResponseEntity<byte[]> receiveTemplate() {
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=stock-receive-template.xlsx")
                .contentType(MediaType.parseMediaType(XLSX_MEDIA_TYPE))
                .body(stockReceiveTemplateService.generateTemplate());
    }

    @GetMapping("/entries")
    @PreAuthorize(SecurityExpressions.SPECIALIST)
    public Page<StockEntryResponse> getEntries(
            @RequestParam(required = false) Long productId,
            @RequestParam(required = false) Long supplierId,
            @RequestParam(required = false) Long locationId,
            @RequestParam(required = false) BatchStatus status,
            @ParameterObject
            @PageableDefault(size = 10)
            @SortDefault.SortDefaults({
                    @SortDefault(sort = "expiryDate", direction = Sort.Direction.ASC),
                    @SortDefault(sort = "receivedDate", direction = Sort.Direction.ASC),
                    @SortDefault(sort = "id", direction = Sort.Direction.ASC)
            }) Pageable pageable) {
        return stockService.getEntries(productId, supplierId, locationId, status, pageable);
    }

    @GetMapping("/entries/{id}/timeline")
    @PreAuthorize(SecurityExpressions.SPECIALIST)
    public List<StockEntryTimelineEventResponse> getEntryTimeline(@PathVariable Long id) {
        return stockService.getEntryTimeline(id);
    }

    @DeleteMapping("/entries/{id}")
    @PreAuthorize(SecurityExpressions.MANAGER)
    public void deleteEntry(@PathVariable Long id) {
        stockService.deleteEntry(id);
    }

    @PostMapping("/entries/{id}/dispose")
    @PreAuthorize(SecurityExpressions.SPECIALIST)
    public StockMovementResponse disposeEntry(@PathVariable Long id,
                                              @Valid @RequestBody(required = false) DisposeStockEntryRequest request) {
        return stockService.disposeEntry(id, request);
    }


    @PostMapping("/entries/{id}/move")
    @PreAuthorize(SecurityExpressions.SPECIALIST)
    public StockEntryResponse moveEntry(@PathVariable Long id,
                                        @Valid @RequestBody MoveStockEntryLocationRequest request) {
        return stockService.moveEntry(id, request);
    }
    @PostMapping("/issue")
    @PreAuthorize(SecurityExpressions.SPECIALIST)
    public IssueStockResponse issue(@RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
                                    @Valid @RequestBody IssueStockRequest request) {
        return stockService.issue(request, idempotencyKey);
    }


    @PostMapping("/issue/by-batch")
    @PreAuthorize(SecurityExpressions.SPECIALIST)
    public IssueStockResponse issueByBatch(
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
            @Valid @RequestBody IssueStockByBatchRequest request) {
        return stockService.issueByBatch(request, idempotencyKey);
    }
    @PostMapping("/issue/by-barcode")
    @PreAuthorize(SecurityExpressions.SPECIALIST)
    public IssueStockResponse issueByBarcode(
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
            @Valid @RequestBody IssueStockByBarcodeRequest request) {
        return stockService.issueByBarcode(request, idempotencyKey);
    }

    @GetMapping("/movements")
    @PreAuthorize(SecurityExpressions.SPECIALIST)
    public Page<StockMovementResponse> getMovements(
            @RequestParam(required = false) Long productId,
            @RequestParam(required = false) Long stockEntryId,
            @RequestParam(required = false) MovementType movementType,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime movedFrom,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime movedTo,
            @RequestParam(required = false) String reason,
            @ParameterObject
            @PageableDefault(size = 10, sort = "movedAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return stockService.searchMovements(productId, stockEntryId, movementType, movedFrom, movedTo, reason, pageable);
    }
}
