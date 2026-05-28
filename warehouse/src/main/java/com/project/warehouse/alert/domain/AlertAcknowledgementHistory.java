package com.project.warehouse.alert.domain;

import com.project.warehouse.shared.audit.AuditableEntity;
import jakarta.persistence.*;

import java.time.LocalDateTime;

@Entity
@Table(
        name = "alert_acknowledgement_history",
        indexes = {
                @Index(name = "idx_alert_ack_history_alert", columnList = "alert_id,acknowledged_at")
        }
)
public class AlertAcknowledgementHistory extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "alert_id", nullable = false)
    private Alert alert;

    @Column(name = "acknowledged_by", nullable = false, length = 100)
    private String acknowledgedBy;

    @Column(name = "acknowledged_at", nullable = false)
    private LocalDateTime acknowledgedAt;

    public Long getId() {
        return id;
    }

    public Alert getAlert() {
        return alert;
    }

    public String getAcknowledgedBy() {
        return acknowledgedBy;
    }

    public LocalDateTime getAcknowledgedAt() {
        return acknowledgedAt;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public void setAlert(Alert alert) {
        this.alert = alert;
    }

    public void setAcknowledgedBy(String acknowledgedBy) {
        this.acknowledgedBy = acknowledgedBy;
    }

    public void setAcknowledgedAt(LocalDateTime acknowledgedAt) {
        this.acknowledgedAt = acknowledgedAt;
    }
}
