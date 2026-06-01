package com.project.warehouse.reports.api;

import com.project.warehouse.reports.dto.ExpirySummaryResponse;
import com.project.warehouse.reports.dto.StockValueResponse;
import com.project.warehouse.reports.dto.WasteRiskResponse;
import com.project.warehouse.reports.application.ReportService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.IntSummaryStatistics;
import java.util.List;
import java.util.Map;
import com.project.warehouse.shared.security.SecurityExpressions;
import org.springframework.security.access.prepost.PreAuthorize;

@PreAuthorize(SecurityExpressions.MANAGER)
@RestController
@RequestMapping("/api/reports")
public class ReportController {

    private final ReportService reportService;

    public ReportController(ReportService reportService) {
        this.reportService = reportService;
    }

    @GetMapping("/stock-value")
    public List<StockValueResponse> stockValue() {
        return reportService.getStockValueReport();
    }

    @GetMapping("/expiry-summary")
    public List<ExpirySummaryResponse> expirySummary(@RequestParam(defaultValue = "7") int days) {
        return reportService.getExpirySummaryReport(days);
    }

    @GetMapping("/waste-risk")
    public List<WasteRiskResponse> wasteRisk(@RequestParam(defaultValue = "7") int days) {
        return reportService.getWasteRiskReport(days);
    }

    @GetMapping("/expiry-stats")
    public Map<String, IntSummaryStatistics> expiryStats(@RequestParam(defaultValue = "7") int days) {
        return reportService.getExpiryQuantityStatsByCategory(days);
    }

    @GetMapping("/rotation")
    public Map<String, Double> rotation() {
        return reportService.getRotationReportDaysByCategory();
    }
}
