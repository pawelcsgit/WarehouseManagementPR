package com.project.warehouse.service;

import com.project.warehouse.admin.time.application.TimeService;
import com.project.warehouse.reports.dto.ExpirySummaryResponse;
import com.project.warehouse.reports.application.ReportService;
import com.project.warehouse.reports.dto.StockValueResponse;
import com.project.warehouse.reports.dto.WasteRiskResponse;
import com.project.warehouse.catalog.category.domain.Category;
import com.project.warehouse.catalog.product.domain.Product;
import com.project.warehouse.stock.domain.StockEntry;
import com.project.warehouse.stock.infrastructure.StockEntryRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReportServiceTest {

    @Mock
    private StockEntryRepository stockEntryRepository;

    @Mock
    private TimeService timeService;

    @InjectMocks
    private ReportService reportService;

    @Test
    void getStockValueReport_shouldGroupByCategoryAndSumValue() {
        StockEntry a = entry(1L, "NAB", "Nabial", "Mleko", 10, new BigDecimal("3.50"), LocalDate.now().plusDays(10));
        StockEntry b = entry(2L, "NAB", "Nabial", "Jogurt", 5, new BigDecimal("4.00"), LocalDate.now().plusDays(8));
        StockEntry c = entry(3L, "WAR", "Warzywa", "Pomidor", 2, new BigDecimal("6.00"), LocalDate.now().plusDays(7));

        when(stockEntryRepository.findAllWithProductAndCategory()).thenReturn(List.of(a, b, c));

        List<StockValueResponse> result = reportService.getStockValueReport();

        assertEquals(2, result.size());
        assertEquals("NAB", result.get(0).categoryCode());
        assertEquals(new BigDecimal("55.00"), result.get(0).totalValue());
        assertEquals("WAR", result.get(1).categoryCode());
        assertEquals(new BigDecimal("12.00"), result.get(1).totalValue());
    }

    @Test
    void getStockValueReport_shouldIgnoreZeroAndNullQuantities() {
        StockEntry valid = entry(1L, "NAB", "Nabial", "Mleko", 3, new BigDecimal("2.00"), LocalDate.now().plusDays(3));
        StockEntry zeroQty = entry(2L, "NAB", "Nabial", "Jogurt", 0, new BigDecimal("4.00"), LocalDate.now().plusDays(3));
        StockEntry nullQty = entry(3L, "WAR", "Warzywa", "Pomidor", 2, new BigDecimal("3.00"), LocalDate.now().plusDays(3));
        nullQty.setQuantityCurrent(null);

        when(stockEntryRepository.findAllWithProductAndCategory()).thenReturn(List.of(valid, zeroQty, nullQty));

        List<StockValueResponse> result = reportService.getStockValueReport();

        assertEquals(1, result.size());
        assertEquals("NAB", result.get(0).categoryCode());
        assertEquals(new BigDecimal("6.00"), result.get(0).totalValue());
    }

    @Test
    void getExpirySummaryReport_shouldReturnExpiredAndExpiringSoonCounts() {
        LocalDate today = LocalDate.now();
        when(timeService.nowDate()).thenReturn(today);
        StockEntry expired = entry(1L, "NAB", "Nabial", "Mleko", 3, new BigDecimal("3.00"), today.minusDays(1));
        StockEntry soon = entry(2L, "NAB", "Nabial", "Jogurt", 2, new BigDecimal("2.00"), today.plusDays(3));
        StockEntry later = entry(3L, "NAB", "Nabial", "Ser", 2, new BigDecimal("5.00"), today.plusDays(30));

        when(stockEntryRepository.findAllWithProductAndCategory()).thenReturn(List.of(expired, soon, later));

        List<ExpirySummaryResponse> result = reportService.getExpirySummaryReport(7);

        assertEquals(1, result.size());
        assertEquals(1L, result.get(0).expiredCount());
        assertEquals(1L, result.get(0).expiringSoonCount());
    }

    @Test
    void getExpirySummaryReport_shouldTreatNegativeThresholdAsZero() {
        LocalDate today = LocalDate.now();
        when(timeService.nowDate()).thenReturn(today);
        StockEntry todayExpiry = entry(1L, "NAB", "Nabial", "Mleko", 2, new BigDecimal("3.00"), today);
        StockEntry tomorrow = entry(2L, "NAB", "Nabial", "Jogurt", 2, new BigDecimal("2.00"), today.plusDays(1));

        when(stockEntryRepository.findAllWithProductAndCategory()).thenReturn(List.of(todayExpiry, tomorrow));

        List<ExpirySummaryResponse> result = reportService.getExpirySummaryReport(-5);

        assertEquals(1, result.size());
        assertEquals(0L, result.get(0).expiredCount());
        assertEquals(1L, result.get(0).expiringSoonCount());
    }

    @Test
    void getWasteRiskReport_shouldFilterByThresholdAndSort() {
        LocalDate today = LocalDate.now();
        when(timeService.nowDate()).thenReturn(today);
        StockEntry first = entry(1L, "NAB", "Nabial", "Mleko", 5, new BigDecimal("3.00"), today.plusDays(2));
        StockEntry second = entry(2L, "NAB", "Nabial", "Jogurt", 4, new BigDecimal("4.00"), today.plusDays(2));
        StockEntry outside = entry(3L, "WAR", "Warzywa", "Pomidor", 1, new BigDecimal("10.00"), today.plusDays(20));

        when(stockEntryRepository.findAllWithProductAndCategory()).thenReturn(List.of(first, second, outside));

        List<WasteRiskResponse> result = reportService.getWasteRiskReport(7);

        assertEquals(2, result.size());
        assertEquals(2L, result.get(0).stockEntryId());
        assertEquals(new BigDecimal("16.00"), result.get(0).estimatedLoss());
        assertEquals(1L, result.get(1).stockEntryId());
    }

    private StockEntry entry(Long id,
                             String categoryCode,
                             String categoryName,
                             String productName,
                             int quantity,
                             BigDecimal price,
                             LocalDate expiryDate) {
        Category category = new Category();
        category.setId(1L);
        category.setCode(categoryCode);
        category.setName(categoryName);

        Product product = new Product();
        product.setId(id);
        product.setName(productName);
        product.setCategory(category);

        StockEntry stockEntry = new StockEntry();
        stockEntry.setId(id);
        stockEntry.setProduct(product);
        stockEntry.setQuantityInitial(quantity);
        stockEntry.setQuantityCurrent(quantity);
        stockEntry.setPurchasePrice(price);
        stockEntry.setExpiryDate(expiryDate);
        stockEntry.setReceivedDate(LocalDate.now().minusDays(1));
        return stockEntry;
    }
}
