package com.onboarding.account.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/** The rules engine's eligibility result for an application, with the rule set version that produced it. */
@Entity
@Table(name = "eligibility_assessment")
public class EligibilityAssessment extends BaseEntity {

  public static final String CURRENT = "CURRENT";

  @Column(name = "application_id", nullable = false)
  private UUID applicationId;

  @Column(name = "ruleset_version_id", nullable = false)
  private UUID rulesetVersionId;

  @Column(name = "is_eligible", nullable = false)
  private boolean eligible;

  @Column(name = "basic_account_eligible", nullable = false)
  private boolean basicAccountEligible;

  @Column(name = "assessed_at", nullable = false)
  private Instant assessedAt;

  @Column(name = "outcome_reason_code", length = 60)
  private String outcomeReasonCode;

  @Column(name = "response_snapshot")
  private String responseSnapshot;

  @Column(name = "evidence_reference", length = 200)
  private String evidenceReference;

  @Column(name = "current_marker", length = 7)
  private String currentMarker;

  protected EligibilityAssessment() {
    // JPA
  }

  public EligibilityAssessment(UUID id, UUID applicationId, UUID rulesetVersionId, boolean eligible,
      boolean basicAccountEligible, Instant assessedAt, String outcomeReasonCode, String responseSnapshot,
      String evidenceReference) {
    super(id);
    this.applicationId = applicationId;
    this.rulesetVersionId = rulesetVersionId;
    this.eligible = eligible;
    this.basicAccountEligible = basicAccountEligible;
    this.assessedAt = assessedAt;
    this.outcomeReasonCode = outcomeReasonCode;
    this.responseSnapshot = responseSnapshot;
    this.evidenceReference = evidenceReference;
    this.currentMarker = CURRENT;
  }

  /** The row stays as history; only the marker is cleared so a new row can become current. */
  public void retire() {
    this.currentMarker = null;
  }

  public UUID getApplicationId() { return applicationId; }
  public UUID getRulesetVersionId() { return rulesetVersionId; }
  public boolean isEligible() { return eligible; }
  public boolean isBasicAccountEligible() { return basicAccountEligible; }
  public Instant getAssessedAt() { return assessedAt; }
  public String getOutcomeReasonCode() { return outcomeReasonCode; }
  public String getResponseSnapshot() { return responseSnapshot; }
  public String getEvidenceReference() { return evidenceReference; }
  public String getCurrentMarker() { return currentMarker; }
}
