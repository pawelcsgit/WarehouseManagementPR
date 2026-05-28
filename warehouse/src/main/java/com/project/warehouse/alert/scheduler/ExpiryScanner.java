package com.project.warehouse.alert.scheduler;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

@Component
public class ExpiryScanner {

    private static final Logger log = LoggerFactory.getLogger(ExpiryScanner.class);

    private final ExpiryService expiryService;

    @Value("${warehouse.expiry.warn-days:7}")
    private int warnDays;

    @Value("${warehouse.expiry.scan-interval-hours:6}")
    private int scanIntervalHours;

    private ScheduledExecutorService scannerExecutor;

    public ExpiryScanner(ExpiryService expiryService) {
        this.expiryService = expiryService;
    }

    @PostConstruct
    public void start() {
        scannerExecutor = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread thread = new Thread(r, "expiry-scanner");
            thread.setDaemon(true);
            return thread;
        });

        scannerExecutor.scheduleAtFixedRate(this::runScanSafely, 0, Math.max(scanIntervalHours, 1), TimeUnit.HOURS);
        log.info("ExpiryScanner started (interval={}h, warnDays={})", scanIntervalHours, warnDays);
    }

    private void runScanSafely() {
        try {
            int queued = expiryService.generateExpiryAlerts(warnDays);
            log.info("ExpiryScanner finished, queued {} alerts", queued);
        } catch (Exception ex) {
            log.error("ExpiryScanner failed", ex);
        }
    }

    @PreDestroy
    public void stop() {
        if (scannerExecutor == null) {
            return;
        }

        scannerExecutor.shutdown();
        try {
            if (!scannerExecutor.awaitTermination(10, TimeUnit.SECONDS)) {
                scannerExecutor.shutdownNow();
            }
        } catch (InterruptedException ex) {
            scannerExecutor.shutdownNow();
            Thread.currentThread().interrupt();
        }
        log.info("ExpiryScanner stopped");
    }
}
