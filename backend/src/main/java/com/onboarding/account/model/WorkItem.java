package com.onboarding.account.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/** Durable background work. The application is a plain UUID column (no association). */
@Entity
@Table(name = "work_item")
public class WorkItem extends BaseEntity {

  @Enumerated(EnumType.STRING)
  @Column(name = "work_type", length = 16, nullable = false)
  private WorkType workType;

  @Enumerated(EnumType.STRING)
  @Column(name = "work_status", length = 12, nullable = false)
  private WorkStatus workStatus;

  @Column(name = "application_id", nullable = false)
  private UUID applicationId;

  @Column(name = "referral_case_id")
  private UUID referralCaseId;

  @Column(name = "application_event_id")
  private Long applicationEventId;

  @Column(name = "idempotency_key", length = 100, nullable = false)
  private String idempotencyKey;

  @Column(name = "attempt_count", nullable = false)
  private int attemptCount;

  @Column(name = "max_attempts", nullable = false)
  private int maxAttempts;

  @Column(name = "next_attempt_at", nullable = false)
  private Instant nextAttemptAt;

  @Column(name = "claimed_by", length = 64)
  private String claimedBy;

  @Column(name = "claimed_at")
  private Instant claimedAt;

  @Column(name = "completed_at")
  private Instant completedAt;

  @Column(name = "last_error_code", length = 60)
  private String lastErrorCode;

  @Column(name = "payload_reference", length = 300)
  private String payloadReference;

  @Column(name = "correlation_id", length = 64, nullable = false)
  private String correlationId;

  protected WorkItem() {
    // JPA
  }

  public WorkItem(UUID id, WorkType workType, UUID applicationId, UUID referralCaseId, Long applicationEventId,
      String idempotencyKey, int maxAttempts, Instant nextAttemptAt, String payloadReference,
      String correlationId) {
    super(id);
    this.workType = workType;
    this.workStatus = WorkStatus.PENDING;
    this.applicationId = applicationId;
    this.referralCaseId = referralCaseId;
    this.applicationEventId = applicationEventId;
    this.idempotencyKey = idempotencyKey;
    this.attemptCount = 0;
    this.maxAttempts = maxAttempts;
    this.nextAttemptAt = nextAttemptAt;
    this.payloadReference = payloadReference;
    this.correlationId = correlationId;
  }

  public boolean isDue(Instant now, Instant staleClaimBefore) {
    return switch (workStatus) {
      case PENDING, RETRY_WAIT -> !nextAttemptAt.isAfter(now);
      case CLAIMED -> claimedAt != null && claimedAt.isBefore(staleClaimBefore) && attemptCount < maxAttempts;
      case COMPLETED, FAILED -> false;
    };
  }

  public void claim(String worker, Instant now) {
    this.workStatus = WorkStatus.CLAIMED;
    this.claimedBy = worker;
    this.claimedAt = now;
    this.attemptCount = attemptCount + 1;
  }

  public void complete(Instant now) {
    this.workStatus = WorkStatus.COMPLETED;
    this.completedAt = now;
    this.lastErrorCode = null;
  }

  public void retryAt(Instant next, String errorCode) {
    this.workStatus = WorkStatus.RETRY_WAIT;
    this.nextAttemptAt = next;
    this.lastErrorCode = errorCode;
    this.claimedBy = null;
  }

  public void fail(String errorCode) {
    this.workStatus = WorkStatus.FAILED;
    this.lastErrorCode = errorCode;
    this.claimedBy = null;
  }

  public WorkType getWorkType() { return workType; }
  public WorkStatus getWorkStatus() { return workStatus; }
  public UUID getApplicationId() { return applicationId; }
  public UUID getReferralCaseId() { return referralCaseId; }
  public Long getApplicationEventId() { return applicationEventId; }
  public String getIdempotencyKey() { return idempotencyKey; }
  public int getAttemptCount() { return attemptCount; }
  public int getMaxAttempts() { return maxAttempts; }
  public Instant getNextAttemptAt() { return nextAttemptAt; }
  public String getClaimedBy() { return claimedBy; }
  public Instant getClaimedAt() { return claimedAt; }
  public Instant getCompletedAt() { return completedAt; }
  public String getLastErrorCode() { return lastErrorCode; }
  public String getPayloadReference() { return payloadReference; }
  public String getCorrelationId() { return correlationId; }
}
