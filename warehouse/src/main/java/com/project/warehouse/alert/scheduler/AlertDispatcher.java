package com.project.warehouse.alert.scheduler;

import com.project.warehouse.alert.domain.Alert;
import com.project.warehouse.alert.infrastructure.AlertRepository;
import com.project.warehouse.shared.notification.application.NotificationService;
import jakarta.annotation.PreDestroy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.Set;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.atomic.AtomicBoolean;

@Component
public class AlertDispatcher {

    private static final Logger log = LoggerFactory.getLogger(AlertDispatcher.class);
    private static final int MAX_ALERTS_PER_TICK = 100;

    private final BlockingQueue<Alert> alertQueue;
    private final Set<String> alertInFlightKeys;
    private final AlertRepository alertRepository;
    private final NotificationService notificationService;

    private final AtomicBoolean running = new AtomicBoolean(false);

    public AlertDispatcher(BlockingQueue<Alert> alertQueue,
                           Set<String> alertInFlightKeys,
                           AlertRepository alertRepository,
                           NotificationService notificationService) {
        this.alertQueue = alertQueue;
        this.alertInFlightKeys = alertInFlightKeys;
        this.alertRepository = alertRepository;
        this.notificationService = notificationService;
    }

    @Scheduled(fixedDelayString = "${warehouse.alert.dispatch-interval-ms:1000}")
    public void dispatchQueuedAlerts() {
        if (!running.compareAndSet(false, true)) {
            return;
        }

        try {
            int processed = 0;
            Alert alert;
            while (processed < MAX_ALERTS_PER_TICK && (alert = alertQueue.poll()) != null) {
                processAlert(alert);
                processed++;
            }
        } finally {
            running.set(false);
        }
    }

    private void processAlert(Alert alert) {
        String key = ExpiryService.alertKey(alert);
        try {
            Alert saved = alertRepository.save(alert);
            notificationService.notifyAlert(saved);

            String productName = alert.getProduct() != null ? alert.getProduct().getName() : "-";
            String entryId = alert.getStockEntry() != null && alert.getStockEntry().getId() != null
                    ? alert.getStockEntry().getId().toString()
                    : "-";
            String expiry = alert.getStockEntry() != null && alert.getStockEntry().getExpiryDate() != null
                    ? alert.getStockEntry().getExpiryDate().toString()
                    : "-";

            log.warn("ALERT [{}] | product={} | stockEntry={} | expiry={}",
                    alert.getAlertType(), productName, entryId, expiry);
        } catch (Exception ex) {
            log.error("AlertDispatcher failed to process alert", ex);
        } finally {
            alertInFlightKeys.remove(key);
        }
    }

    private void drainRemainingAlerts() {
        Alert alert;
        while ((alert = alertQueue.poll()) != null) {
            processAlert(alert);
        }
    }

    @PreDestroy
    public void stop() {
        drainRemainingAlerts();
        log.info("AlertDispatcher stopped");
    }
}
