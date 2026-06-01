package com.project.warehouse.shared.integrations.dataexchange.api;

import com.project.warehouse.shared.integrations.dataexchange.dto.ImportResultResponse;
import com.project.warehouse.shared.integrations.dataexchange.application.DataExchangeService;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.nio.charset.StandardCharsets;
import com.project.warehouse.shared.security.SecurityExpressions;
import org.springframework.security.access.prepost.PreAuthorize;

@PreAuthorize(SecurityExpressions.MANAGER)
@RestController
@RequestMapping("/api/data")
public class DataExchangeController {

    private final DataExchangeService dataExchangeService;

    public DataExchangeController(DataExchangeService dataExchangeService) {
        this.dataExchangeService = dataExchangeService;
    }

    @PostMapping("/import/products")
    public ImportResultResponse importProducts(@RequestParam("file") MultipartFile file) {
        return new ImportResultResponse(dataExchangeService.importProducts(file));
    }

    @PostMapping("/import/deliveries")
    public ImportResultResponse importDeliveries(@RequestParam("file") MultipartFile file) {
        return new ImportResultResponse(dataExchangeService.importDeliveries(file));
    }

    @GetMapping("/export/stock")
    public ResponseEntity<String> exportStock() {
        return csv("stock.csv", dataExchangeService.exportStock());
    }

    @GetMapping("/export/stock-value")
    public ResponseEntity<String> exportStockValue() {
        return csv("stock-value.csv", dataExchangeService.exportStockValue());
    }

    @GetMapping("/export/alerts")
    public ResponseEntity<String> exportAlerts() {
        return csv("alerts.csv", dataExchangeService.exportAlerts());
    }

    @GetMapping("/export/movements")
    public ResponseEntity<String> exportMovements() {
        return csv("stock-movements.csv", dataExchangeService.exportMovements());
    }

    private ResponseEntity<String> csv(String filename, String content) {
        return ResponseEntity.ok()
                .contentType(new MediaType("text", "csv", StandardCharsets.UTF_8))
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename(filename).build().toString())
                .body(content);
    }
}
