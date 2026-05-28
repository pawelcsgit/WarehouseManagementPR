package com.project.warehouse.reports.application;

import com.project.warehouse.reports.dto.ExpirySummaryResponse;
import com.project.warehouse.reports.dto.StockValueResponse;
import com.project.warehouse.reports.dto.WasteRiskResponse;
import com.project.warehouse.admin.time.application.TimeService;
import com.project.warehouse.stock.domain.StockEntry;
import com.project.warehouse.stock.infrastructure.StockEntryRepository;
import io.micrometer.core.annotation.Timed;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.IntSummaryStatistics;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class ReportService {

    private final StockEntryRepository stockEntryRepository;
    private final TimeService timeService;

    public ReportService(StockEntryRepository stockEntryRepository, TimeService timeService) {
        this.stockEntryRepository = stockEntryRepository;
        this.timeService = timeService;
    }

    @Timed(value = "warehouse.reports.execution", extraTags = {"report", "stock_value"})
    public List<StockValueResponse> getStockValueReport() {
        Map<CategoryKey, BigDecimal> totalsByCategory = getPositiveEntries().stream()
                .collect(Collectors.groupingBy(
                        e -> categoryKey(e),
                        Collectors.reducing(
                                BigDecimal.ZERO,
                                this::entryValue,
                                BigDecimal::add
                        )
                ));

        return totalsByCategory.entrySet().stream()
                .sorted(Map.Entry.comparingByKey(Comparator.comparing(CategoryKey::name, String.CASE_INSENSITIVE_ORDER)))
                .map(e -> new StockValueResponse(e.getKey().code(), e.getKey().name(), e.getValue()))
                .toList();
    }

    @Timed(value = "warehouse.reports.execution", extraTags = {"report", "expiry_summary"})
    public List<ExpirySummaryResponse> getExpirySummaryReport(int daysThreshold) {
        int safeDays = Math.max(daysThreshold, 0);
        LocalDate today = timeService.nowDate();
        LocalDate threshold = today.plusDays(safeDays);

        Map<CategoryKey, List<StockEntry>> entriesByCategory = getPositiveEntries().stream()
                .collect(Collectors.groupingBy(this::categoryKey));

        return entriesByCategory.entrySet().stream()
                .map(entry -> {
                    long expiredCount = entry.getValue().stream()
                            .filter(se -> se.getExpiryDate().isBefore(today))
                            .count();

                    long expiringSoonCount = entry.getValue().stream()
                            .filter(se -> !se.getExpiryDate().isBefore(today) && !se.getExpiryDate().isAfter(threshold))
                            .count();

                    return new ExpirySummaryResponse(
                            entry.getKey().code(),
                            entry.getKey().name(),
                            expiringSoonCount,
                            expiredCount
                    );
                })
                .sorted(Comparator.comparing(ExpirySummaryResponse::categoryName, String.CASE_INSENSITIVE_ORDER))
                .toList();
    }

    @Timed(value = "warehouse.reports.execution", extraTags = {"report", "waste_risk"})
    public List<WasteRiskResponse> getWasteRiskReport(int daysThreshold) {
        int safeDays = Math.max(daysThreshold, 0);
        LocalDate threshold = timeService.nowDate().plusDays(safeDays);

        return getPositiveEntries().stream()
                .filter(se -> !se.getExpiryDate().isAfter(threshold))
                .map(se -> new WasteRiskResponse(
                        se.getId(),
                        se.getProduct().getId(),
                        se.getProduct().getName(),
                        se.getExpiryDate(),
                        se.getQuantityCurrent(),
                        entryValue(se)
                ))
                .sorted(Comparator
                        .comparing(WasteRiskResponse::expiryDate)
                        .thenComparing(WasteRiskResponse::estimatedLoss, Comparator.reverseOrder()))
                .toList();
    }

    @Timed(value = "warehouse.reports.execution", extraTags = {"report", "expiry_quantity_stats"})
    public Map<String, IntSummaryStatistics> getExpiryQuantityStatsByCategory(int daysThreshold) {
        int safeDays = Math.max(daysThreshold, 0);
        LocalDate threshold = timeService.nowDate().plusDays(safeDays);

        return getPositiveEntries().stream()
                .filter(se -> !se.getExpiryDate().isAfter(threshold))
                .collect(Collectors.groupingBy(
                        se -> se.getProduct().getCategory().getName(),
                        Collectors.summarizingInt(StockEntry::getQuantityCurrent)
                ));
    }

    @Timed(value = "warehouse.reports.execution", extraTags = {"report", "rotation"})
    public Map<String, Double> getRotationReportDaysByCategory() {
        return getPositiveEntries().stream()
                .collect(Collectors.groupingBy(
                        se -> se.getProduct().getCategory().getName(),
                        Collectors.averagingLong(se -> ChronoUnit.DAYS.between(se.getReceivedDate(), se.getExpiryDate()))
                ));
    }

    private List<StockEntry> getPositiveEntries() {
        return stockEntryRepository.findAllWithProductAndCategory().stream()
                .filter(se -> se.getQuantityCurrent() != null && se.getQuantityCurrent() > 0)
                .toList();
    }

    private BigDecimal entryValue(StockEntry stockEntry) {
        return stockEntry.getPurchasePrice().multiply(BigDecimal.valueOf(stockEntry.getQuantityCurrent()));
    }

    private CategoryKey categoryKey(StockEntry stockEntry) {
        return new CategoryKey(
                stockEntry.getProduct().getCategory().getCode(),
                stockEntry.getProduct().getCategory().getName()
        );
    }

    private record CategoryKey(String code, String name) {}
}
