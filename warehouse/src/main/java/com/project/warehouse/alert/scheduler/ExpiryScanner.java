package com.project.warehouse.alert.scheduler;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.concurrent.atomic.AtomicBoolean;

@Component
public class ExpiryScanner {

    private static final Logger log = LoggerFactory.getLogger(ExpiryScanner.class);

    private final ExpiryService expiryService;

    @Value("${warehouse.expiry.warn-days:7}")
    private int warnDays;

    @Value("${warehouse.expiry.scan-interval-hours:6}")
    private int scanIntervalHours;

    private final AtomicBoolean running = new AtomicBoolean(false);

    public ExpiryScanner(ExpiryService expiryService) {
        this.expiryService = expiryService;
    }

    @Scheduled(
            initialDelayString = "${warehouse.expiry.initial-delay-ms:0}",
            fixedDelayString = "#{${warehouse.expiry.scan-interval-hours:6} * 3600000}"
    )
    public void runScanSafely() {
        if (!running.compareAndSet(false, true)) {
            log.warn("ExpiryScanner skipped because previous scan is still running");
            return;
        }
        try {
            int queued = expiryService.generateExpiryAlerts(warnDays);
            log.info("ExpiryScanner finished, queued {} alerts (interval={}h, warnDays={})",
                    queued, scanIntervalHours, warnDays);
        } catch (Exception ex) {
            log.error("ExpiryScanner failed", ex);
        } finally {
            running.set(false);
        }
    }
}
