package com.project.warehouse.admin.expiry.domain;

import com.project.warehouse.shared.audit.AuditableEntity;
import jakarta.persistence.*;

import java.time.LocalDateTime;

@Entity
@Table(
        name = "expiry_scan_history",
        indexes = {
                @Index(name = "idx_expiry_scan_history_scanned_at", columnList = "scanned_at")
        }
)
public class ExpiryScanHistory extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "trigger_source", nullable = false, length = 30)
    private String triggerSource;

    @Column(name = "warn_days", nullable = false)
    private Integer warnDays;

    @Column(name = "queued_alerts", nullable = false)
    private Integer queuedAlerts;

    @Column(name = "scanned_at", nullable = false)
    private LocalDateTime scannedAt;

    public Long getId() {
        return id;
    }

    public String getTriggerSource() {
        return triggerSource;
    }

    public Integer getWarnDays() {
        return warnDays;
    }

    public Integer getQueuedAlerts() {
        return queuedAlerts;
    }

    public LocalDateTime getScannedAt() {
        return scannedAt;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public void setTriggerSource(String triggerSource) {
        this.triggerSource = triggerSource;
    }

    public void setWarnDays(Integer warnDays) {
        this.warnDays = warnDays;
    }

    public void setQueuedAlerts(Integer queuedAlerts) {
        this.queuedAlerts = queuedAlerts;
    }

    public void setScannedAt(LocalDateTime scannedAt) {
        this.scannedAt = scannedAt;
    }
}
