package com.onboarding.account.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "idempotency_record")
public class IdempotencyRecord extends BaseEntity {

  @Column(name = "idempotency_key", length = 100, nullable = false)
  private String idempotencyKey;

  @Column(name = "operation_name", length = 60, nullable = false)
  private String operationName;

  @Column(name = "principal_reference", length = 64, nullable = false)
  private String principalReference;

  @Column(name = "request_hash", length = 64, nullable = false)
  private String requestHash;

  @Column(name = "application_id")
  private UUID applicationId;

  @Enumerated(EnumType.STRING)
  @Column(name = "record_state", length = 12, nullable = false)
  private RecordState recordState;

  @Column(name = "response_status")
  private Integer responseStatus;

  @Column(name = "response_reference", length = 200)
  private String responseReference;

  @Column(name = "expires_at", nullable = false)
  private Instant expiresAt;

  protected IdempotencyRecord() {
    // JPA
  }

  public IdempotencyRecord(UUID id, String idempotencyKey, String operationName, String principalReference,
      String requestHash, UUID applicationId, Instant expiresAt) {
    super(id);
    this.idempotencyKey = idempotencyKey;
    this.operationName = operationName;
    this.principalReference = principalReference;
    this.requestHash = requestHash;
    this.applicationId = applicationId;
    this.expiresAt = expiresAt;
    this.recordState = RecordState.IN_PROGRESS;
  }

  public void complete(int status, String reference) {
    this.recordState = RecordState.COMPLETED;
    this.responseStatus = status;
    this.responseReference = reference;
  }

  public String getIdempotencyKey() { return idempotencyKey; }
  public String getOperationName() { return operationName; }
  public String getPrincipalReference() { return principalReference; }
  public String getRequestHash() { return requestHash; }
  public UUID getApplicationId() { return applicationId; }
  public RecordState getRecordState() { return recordState; }
  public Integer getResponseStatus() { return responseStatus; }
  public String getResponseReference() { return responseReference; }
  public Instant getExpiresAt() { return expiresAt; }
}
