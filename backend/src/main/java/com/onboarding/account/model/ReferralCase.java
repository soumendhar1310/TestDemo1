package com.onboarding.account.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/** A case an analyst must decide. At most one open case per application and trigger. */
@Entity
@Table(name = "referral_case")
public class ReferralCase extends BaseEntity {

  public static final String OPEN = "OPEN";

  @Column(name = "case_reference", length = 32, nullable = false)
  private String caseReference;

  @Column(name = "application_id", nullable = false)
  private UUID applicationId;

  @Enumerated(EnumType.STRING)
  @Column(name = "trigger_type", length = 24, nullable = false)
  private ReferralTrigger triggerType;

  @Enumerated(EnumType.STRING)
  @Column(name = "case_status", length = 12, nullable = false)
  private CaseStatus caseStatus;

  @Column(name = "decision_target_at", nullable = false)
  private Instant decisionTargetAt;

  @Column(name = "open_marker", length = 4)
  private String openMarker;

  @Column(name = "case_management_reference", length = 120)
  private String caseManagementReference;

  @Column(name = "resolved_at")
  private Instant resolvedAt;

  @Column(name = "correlation_id", length = 64)
  private String correlationId;

  @Column(name = "created_by", length = 64)
  private String createdBy;

  @Column(name = "updated_by", length = 64)
  private String updatedBy;

  protected ReferralCase() {
    // JPA
  }

  public ReferralCase(UUID id, String caseReference, UUID applicationId, ReferralTrigger trigger,
      Instant decisionTargetAt, String correlationId, String actor) {
    super(id);
    this.caseReference = caseReference;
    this.applicationId = applicationId;
    this.triggerType = trigger;
    this.caseStatus = CaseStatus.OPEN;
    this.openMarker = OPEN;
    this.decisionTargetAt = decisionTargetAt;
    this.correlationId = correlationId;
    this.createdBy = actor;
    this.updatedBy = actor;
  }

  public void assigned(String actor) {
    if (caseStatus == CaseStatus.OPEN) {
      this.caseStatus = CaseStatus.ASSIGNED;
    }
    this.updatedBy = actor;
  }

  public void linkCaseManagement(String reference, String actor) {
    this.caseManagementReference = reference;
    this.updatedBy = actor;
  }

  public void underReview(String actor) {
    if (caseStatus == CaseStatus.OPEN || caseStatus == CaseStatus.ASSIGNED) {
      this.caseStatus = CaseStatus.UNDER_REVIEW;
    }
    this.updatedBy = actor;
  }

  /** The analyst's decision resolves the case and clears the open marker. */
  public void decided(Instant at, String actor) {
    this.caseStatus = CaseStatus.DECIDED;
    this.openMarker = null;
    this.resolvedAt = at;
    this.updatedBy = actor;
  }

  /** Closed because another decision on the same application settled it. */
  public void closed(Instant at, String actor) {
    this.caseStatus = CaseStatus.CLOSED;
    this.openMarker = null;
    this.resolvedAt = at;
    this.updatedBy = actor;
  }

  public void touch(String actor) {
    this.updatedBy = actor;
  }

  public boolean isOpen() {
    return openMarker != null;
  }

  public String getCaseReference() { return caseReference; }
  public UUID getApplicationId() { return applicationId; }
  public ReferralTrigger getTriggerType() { return triggerType; }
  public CaseStatus getCaseStatus() { return caseStatus; }
  public Instant getDecisionTargetAt() { return decisionTargetAt; }
  public String getOpenMarker() { return openMarker; }
  public String getCaseManagementReference() { return caseManagementReference; }
  public Instant getResolvedAt() { return resolvedAt; }
  public String getCorrelationId() { return correlationId; }
  public String getCreatedBy() { return createdBy; }
  public String getUpdatedBy() { return updatedBy; }
}
