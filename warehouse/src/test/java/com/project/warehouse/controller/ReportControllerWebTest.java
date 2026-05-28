package com.project.warehouse.controller;

import com.project.warehouse.reports.dto.ExpirySummaryResponse;
import com.project.warehouse.reports.api.ReportController;
import com.project.warehouse.reports.dto.StockValueResponse;
import com.project.warehouse.reports.dto.WasteRiskResponse;
import com.project.warehouse.shared.exception.GlobalExceptionHandler;
import com.project.warehouse.reports.application.ReportService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.IntSummaryStatistics;
import java.util.List;
import java.util.Map;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = ReportController.class)
@AutoConfigureMockMvc(addFilters = false)
@Import(GlobalExceptionHandler.class)
class ReportControllerWebTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ReportService reportService;

    @Test
    void stockValue_shouldReturnOk() throws Exception {
        when(reportService.getStockValueReport()).thenReturn(List.of(
                new StockValueResponse("NAB", "Nabial", new BigDecimal("12.50"))
        ));

        mockMvc.perform(get("/api/reports/stock-value"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].categoryCode").value("NAB"))
                .andExpect(jsonPath("$[0].totalValue").value(12.50));
    }

    @Test
    void expirySummary_shouldForwardDaysParam() throws Exception {
        when(reportService.getExpirySummaryReport(3)).thenReturn(List.of(
                new ExpirySummaryResponse("NAB", "Nabial", 2L, 1L)
        ));

        mockMvc.perform(get("/api/reports/expiry-summary").param("days", "3"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].expiredCount").value(1));

        verify(reportService).getExpirySummaryReport(3);
    }

    @Test
    void wasteRisk_shouldUseDefaultDaysParam() throws Exception {
        when(reportService.getWasteRiskReport(7)).thenReturn(List.of(
                new WasteRiskResponse(1L, 1L, "Mleko", LocalDate.now().plusDays(1), 3, new BigDecimal("10.50"))
        ));

        mockMvc.perform(get("/api/reports/waste-risk"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].productName").value("Mleko"));

        verify(reportService).getWasteRiskReport(7);
    }

    @Test
    void expiryStats_shouldForwardDaysParam() throws Exception {
        IntSummaryStatistics stats = new IntSummaryStatistics();
        stats.accept(2);
        stats.accept(5);
        when(reportService.getExpiryQuantityStatsByCategory(10)).thenReturn(Map.of("Nabial", stats));

        mockMvc.perform(get("/api/reports/expiry-stats").param("days", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.Nabial.count").value(2))
                .andExpect(jsonPath("$.Nabial.min").value(2))
                .andExpect(jsonPath("$.Nabial.max").value(5));

        verify(reportService).getExpiryQuantityStatsByCategory(10);
    }

    @Test
    void rotation_shouldReturnMap() throws Exception {
        when(reportService.getRotationReportDaysByCategory()).thenReturn(Map.of(
                "Nabial", 12.5,
                "Warzywa", 6.0
        ));

        mockMvc.perform(get("/api/reports/rotation"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.Nabial").value(12.5))
                .andExpect(jsonPath("$.Warzywa").value(6.0));

        verify(reportService).getRotationReportDaysByCategory();
    }
}
