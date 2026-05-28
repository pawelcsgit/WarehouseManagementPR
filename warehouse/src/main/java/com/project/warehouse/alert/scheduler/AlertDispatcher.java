package com.project.warehouse.alert.scheduler;

import com.project.warehouse.alert.domain.Alert;
import com.project.warehouse.alert.infrastructure.AlertRepository;
import com.project.warehouse.shared.notification.application.NotificationService;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.Set;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.TimeUnit;

@Component
public class AlertDispatcher implements Runnable {

    private static final Logger log = LoggerFactory.getLogger(AlertDispatcher.class);

    private final BlockingQueue<Alert> alertQueue;
    private final Set<String> alertInFlightKeys;
    private final AlertRepository alertRepository;
    private final NotificationService notificationService;

    private volatile boolean running = true;
    private Thread dispatcherThread;

    public AlertDispatcher(BlockingQueue<Alert> alertQueue,
                           Set<String> alertInFlightKeys,
                           AlertRepository alertRepository,
                           NotificationService notificationService) {
        this.alertQueue = alertQueue;
        this.alertInFlightKeys = alertInFlightKeys;
        this.alertRepository = alertRepository;
        this.notificationService = notificationService;
    }

    @PostConstruct
    public void start() {
        dispatcherThread = new Thread(this, "alert-dispatcher");
        dispatcherThread.setDaemon(true);
        dispatcherThread.start();
        log.info("AlertDispatcher started");
    }

    @Override
    public void run() {
        while (running && !Thread.currentThread().isInterrupted()) {
            try {
                Alert alert = alertQueue.poll(1, TimeUnit.SECONDS);
                if (alert != null) {
                    processAlert(alert);
                }
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
                break;
            }
        }

        drainRemainingAlerts();
        log.info("AlertDispatcher stopped");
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
        running = false;
        if (dispatcherThread != null) {
            dispatcherThread.interrupt();
            try {
                dispatcherThread.join(5_000);
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
            }
        }
    }
}
