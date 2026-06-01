package com.project.warehouse.alert.scheduler;

import com.project.warehouse.admin.expiry.dto.ExpiryScanHistoryResponse;
import com.project.warehouse.alert.domain.Alert;
import com.project.warehouse.alert.domain.AlertType;
import com.project.warehouse.admin.expiry.domain.ExpiryScanHistory;
import com.project.warehouse.catalog.product.domain.Product;
import com.project.warehouse.admin.time.application.TimeService;
import com.project.warehouse.stock.domain.StockEntry;
import com.project.warehouse.alert.infrastructure.AlertRepository;
import com.project.warehouse.alert.infrastructure.ExpiryScanHistoryRepository;
import com.project.warehouse.catalog.product.infrastructure.ProductRepository;
import com.project.warehouse.disposal.application.DisposalService;
import com.project.warehouse.stock.infrastructure.StockEntryRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.BlockingQueue;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class ExpiryService {

    private static final Logger log = LoggerFactory.getLogger(ExpiryService.class);

    private final StockEntryRepository stockEntryRepository;
    private final ProductRepository productRepository;
    private final AlertRepository alertRepository;
    private final ExpiryScanHistoryRepository expiryScanHistoryRepository;
    private final BlockingQueue<Alert> alertQueue;
    private final Set<String> alertInFlightKeys;
    private final TimeService timeService;
    private final DisposalService disposalService;

    public ExpiryService(StockEntryRepository stockEntryRepository,
                         ProductRepository productRepository,
                         AlertRepository alertRepository,
                         ExpiryScanHistoryRepository expiryScanHistoryRepository,
                         BlockingQueue<Alert> alertQueue,
                         Set<String> alertInFlightKeys,
                         TimeService timeService,
                         DisposalService disposalService) {
        this.stockEntryRepository = stockEntryRepository;
        this.productRepository = productRepository;
        this.alertRepository = alertRepository;
        this.expiryScanHistoryRepository = expiryScanHistoryRepository;
        this.alertQueue = alertQueue;
        this.alertInFlightKeys = alertInFlightKeys;
        this.timeService = timeService;
        this.disposalService = disposalService;
    }

    @Transactional
    public int generateExpiryAlerts(int warnDays) {
        return generateExpiryAlerts(warnDays, "SCHEDULED");
    }

    @Transactional
    public int generateManualExpiryAlerts(int warnDays) {
        return generateExpiryAlerts(warnDays, "MANUAL");
    }

    public Page<ExpiryScanHistoryResponse> getScanHistory(Pageable pageable) {
        return expiryScanHistoryRepository.findAllByOrderByScannedAtDesc(pageable)
                .map(this::toScanHistoryResponse);
    }

    private int generateExpiryAlerts(int warnDays, String triggerSource) {
        int safeWarnDays = Math.max(warnDays, 0);
        LocalDate today = timeService.nowDate();
        LocalDate threshold = today.plusDays(safeWarnDays);

        List<StockEntry> allEntries = stockEntryRepository.findAllWithProductAndCategory();
        List<StockEntry> positiveEntries = allEntries.stream()
                .filter(se -> se.getQuantityCurrent() != null && se.getQuantityCurrent() > 0)
                .toList();

        int queued = 0;

        for (StockEntry entry : positiveEntries) {
            LocalDate expiryDate = entry.getExpiryDate();
            if (expiryDate.isBefore(today)) {
                queued += enqueueStockEntryAlert(entry, AlertType.EXPIRED);
                continue;
            }

            if (!expiryDate.isAfter(threshold)) {
                queued += enqueueStockEntryAlert(entry, AlertType.EXPIRING_SOON);
            }
        }

        queued += enqueueLowStockAlerts(allEntries);
        int pendingDisposals = disposalService.createPendingForExpiredEntries(triggerSource + "_EXPIRY");

        log.info("ExpiryService: queued {} alerts and created {} pending disposals (warnDays={})", queued, pendingDisposals, safeWarnDays);
        saveScanHistory(triggerSource, safeWarnDays, queued);
        return queued;
    }

    private void saveScanHistory(String triggerSource, int warnDays, int queuedAlerts) {
        ExpiryScanHistory history = new ExpiryScanHistory();
        history.setTriggerSource(triggerSource);
        history.setWarnDays(warnDays);
        history.setQueuedAlerts(queuedAlerts);
        history.setScannedAt(timeService.nowDateTime());
        expiryScanHistoryRepository.save(history);
    }

    private ExpiryScanHistoryResponse toScanHistoryResponse(ExpiryScanHistory history) {
        return new ExpiryScanHistoryResponse(
                history.getId(),
                history.getTriggerSource(),
                history.getWarnDays(),
                history.getQueuedAlerts(),
                history.getScannedAt(),
                history.getCreatedBy()
        );
    }

    private int enqueueLowStockAlerts(List<StockEntry> allEntries) {
        Map<Long, Integer> quantityByProductId = allEntries.stream()
                .collect(Collectors.groupingBy(
                        se -> se.getProduct().getId(),
                        Collectors.summingInt(se -> se.getQuantityCurrent() == null ? 0 : Math.max(se.getQuantityCurrent(), 0))
                ));

        int queued = 0;
        for (Product product : productRepository.findAll()) {
            int minLevel = product.getMinStockLevel() == null ? 0 : product.getMinStockLevel();
            int total = quantityByProductId.getOrDefault(product.getId(), 0);

            if (total <= minLevel) {
                queued += enqueueProductAlert(product, AlertType.LOW_STOCK);
            }
        }
        return queued;
    }

    private int enqueueStockEntryAlert(StockEntry entry, AlertType type) {
        if (entry.getId() == null) {
            return 0;
        }
        if (alertRepository.existsByStockEntryIdAndAlertTypeAndAcknowledgedFalse(entry.getId(), type)) {
            return 0;
        }

        Alert alert = new Alert();
        alert.setProduct(entry.getProduct());
        alert.setStockEntry(entry);
        alert.setAlertType(type);
        alert.setAcknowledged(false);

        String key = alertKey(type, entry.getProduct().getId(), entry.getId());
        return offerToQueue(alert, key);
    }

    private int enqueueProductAlert(Product product, AlertType type) {
        if (product.getId() == null) {
            return 0;
        }
        if (alertRepository.existsByProductIdAndAlertTypeAndAcknowledgedFalse(product.getId(), type)) {
            return 0;
        }

        Alert alert = new Alert();
        alert.setProduct(product);
        alert.setStockEntry(null);
        alert.setAlertType(type);
        alert.setAcknowledged(false);

        String key = alertKey(type, product.getId(), null);
        return offerToQueue(alert, key);
    }

    private int offerToQueue(Alert alert, String key) {
        if (!alertInFlightKeys.add(key)) {
            return 0;
        }

        try {
            alertQueue.put(alert);
            return 1;
        } catch (InterruptedException e) {
            alertInFlightKeys.remove(key);
            Thread.currentThread().interrupt();
            return 0;
        }
    }

    public static String alertKey(Alert alert) {
        Long productId = alert.getProduct() != null ? alert.getProduct().getId() : null;
        Long stockEntryId = alert.getStockEntry() != null ? alert.getStockEntry().getId() : null;
        return alertKey(alert.getAlertType(), productId, stockEntryId);
    }

    public static String alertKey(AlertType type, Long productId, Long stockEntryId) {
        return type + "|" + (productId == null ? "-" : productId) + "|" + (stockEntryId == null ? "-" : stockEntryId);
    }
}
