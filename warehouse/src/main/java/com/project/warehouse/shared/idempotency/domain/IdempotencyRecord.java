package com.project.warehouse.shared.idempotency.domain;

import com.project.warehouse.shared.audit.AuditableEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

@Entity
@Table(
        name = "idempotency_records",
        indexes = {
                @Index(name = "idx_idempotency_key", columnList = "idempotency_key", unique = true)
        }
)
public class IdempotencyRecord extends AuditableEntity {

    public static final String STATUS_PROCESSING = "PROCESSING";
    public static final String STATUS_COMPLETED = "COMPLETED";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "idempotency_key", nullable = false, unique = true, length = 100)
    private String idempotencyKey;

    @Column(name = "operation_type", nullable = false, length = 50)
    private String operationType;

    @Column(name = "request_hash", nullable = false, length = 64)
    private String requestHash;

    @Column(nullable = false, length = 30)
    private String status;

    @Column(name = "response_json", columnDefinition = "nvarchar(max)")
    private String responseJson;

    @Column(name = "expires_at")
    private LocalDateTime expiresAt;

    @Column(name = "operation_id", length = 64)
    private String operationId;

    @Column(name = "product_id")
    private Long productId;

    @Column(name = "requested_quantity")
    private Integer requestedQuantity;

    @Column(name = "issued_quantity")
    private Integer issuedQuantity;

    @Column(name = "remaining_quantity")
    private Integer remainingQuantity;

    public Long getId() {
        return id;
    }

    public String getIdempotencyKey() {
        return idempotencyKey;
    }

    public String getOperationType() {
        return operationType;
    }

    public String getRequestHash() {
        return requestHash;
    }

    public String getStatus() {
        return status;
    }

    public String getResponseJson() {
        return responseJson;
    }

    public LocalDateTime getExpiresAt() {
        return expiresAt;
    }

    public String getOperationId() {
        return operationId;
    }

    public Long getProductId() {
        return productId;
    }

    public Integer getRequestedQuantity() {
        return requestedQuantity;
    }

    public Integer getIssuedQuantity() {
        return issuedQuantity;
    }

    public Integer getRemainingQuantity() {
        return remainingQuantity;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public void setIdempotencyKey(String idempotencyKey) {
        this.idempotencyKey = idempotencyKey;
    }

    public void setOperationType(String operationType) {
        this.operationType = operationType;
    }

    public void setRequestHash(String requestHash) {
        this.requestHash = requestHash;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public void setResponseJson(String responseJson) {
        this.responseJson = responseJson;
    }

    public void setExpiresAt(LocalDateTime expiresAt) {
        this.expiresAt = expiresAt;
    }

    public void setOperationId(String operationId) {
        this.operationId = operationId;
    }

    public void setProductId(Long productId) {
        this.productId = productId;
    }

    public void setRequestedQuantity(Integer requestedQuantity) {
        this.requestedQuantity = requestedQuantity;
    }

    public void setIssuedQuantity(Integer issuedQuantity) {
        this.issuedQuantity = issuedQuantity;
    }

    public void setRemainingQuantity(Integer remainingQuantity) {
        this.remainingQuantity = remainingQuantity;
    }
}
