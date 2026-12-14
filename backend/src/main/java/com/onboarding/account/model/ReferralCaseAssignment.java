package com.onboarding.account.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/** Assignment of a referral case to an analyst. One active row per case. */
@Entity
@Table(name = "referral_case_assignment")
public class ReferralCaseAssignment extends BaseEntity {

  public static final String ACTIVE = "ACTIVE";

  @Column(name = "referral_case_id", nullable = false)
  private UUID referralCaseId;

  @Column(name = "analyst_id", nullable = false)
  private UUID analystId;

  @Column(name = "assigned_at", nullable = false)
  private Instant assignedAt;

  @Column(name = "unassigned_at")
  private Instant unassignedAt;

  @Column(name = "active_marker", length = 6)
  private String activeMarker;

  @Column(name = "assigned_by", length = 64, nullable = false)
  private String assignedBy;

  @Column(name = "assignment_reason", length = 300)
  private String assignmentReason;

  protected ReferralCaseAssignment() {
    // JPA
  }

  public ReferralCaseAssignment(UUID id, UUID caseId, UUID analystId, Instant at, String assignedBy,
      String reason) {
    super(id);
    this.referralCaseId = caseId;
    this.analystId = analystId;
    this.assignedAt = at;
    this.activeMarker = ACTIVE;
    this.assignedBy = assignedBy;
    this.assignmentReason = reason;
  }

  public void unassign(Instant at) {
    this.unassignedAt = at;
    this.activeMarker = null;
  }

  public UUID getReferralCaseId() { return referralCaseId; }
  public UUID getAnalystId() { return analystId; }
  public Instant getAssignedAt() { return assignedAt; }
  public Instant getUnassignedAt() { return unassignedAt; }
  public String getActiveMarker() { return activeMarker; }
  public String getAssignedBy() { return assignedBy; }
  public String getAssignmentReason() { return assignmentReason; }
}
