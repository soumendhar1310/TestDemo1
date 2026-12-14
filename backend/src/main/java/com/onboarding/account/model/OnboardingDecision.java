package com.onboarding.account.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/** The accountable onboarding decision. One is current per application. */
@Entity
@Table(name = "onboarding_decision")
public class OnboardingDecision extends BaseEntity {

  @Column(name = "application_id", nullable = false)
  private UUID applicationId;

  @Column(name = "referral_case_id")
  private UUID referralCaseId;

  @Column(name = "analyst_id")
  private UUID analystId;

  @Enumerated(EnumType.STRING)
  @Column(name = "decision_source", length = 14, nullable = false)
  private DecisionSource decisionSource;

  @Enumerated(EnumType.STRING)
  @Column(name = "outcome", length = 10, nullable = false)
  private DecisionOutcome outcome;

  @Column(name = "decided_at", nullable = false)
  private Instant decidedAt;

  @Column(name = "ruleset_version_id")
  private UUID rulesetVersionId;

  @Column(name = "vulnerability_review_id")
  private UUID vulnerabilityReviewId;

  @Column(name = "basic_account_offered", nullable = false)
  private boolean basicAccountOffered;

  @Column(name = "decision_evidence", length = 500)
  private String decisionEvidence;

  @Column(name = "current_marker", length = 7)
  private String currentMarker;

  @Column(name = "correlation_id", length = 64)
  private String correlationId;

  protected OnboardingDecision() {
    // JPA
  }

  public OnboardingDecision(UUID id, UUID applicationId, UUID referralCaseId, UUID analystId, DecisionSource decisionSource, DecisionOutcome outcome, Instant decidedAt, UUID rulesetVersionId, UUID vulnerabilityReviewId, boolean basicAccountOffered, String decisionEvidence, String correlationId) {
    super(id);
    this.applicationId = applicationId;
    this.referralCaseId = referralCaseId;
    this.analystId = analystId;
    this.decisionSource = decisionSource;
    this.outcome = outcome;
    this.decidedAt = decidedAt;
    this.rulesetVersionId = rulesetVersionId;
    this.vulnerabilityReviewId = vulnerabilityReviewId;
    this.basicAccountOffered = basicAccountOffered;
    this.decisionEvidence = decisionEvidence;
    this.currentMarker = CURRENT;
    this.correlationId = correlationId;
  }

  public static final String CURRENT = "CURRENT";

  public void retire() {
    this.currentMarker = null;
  }

  public UUID getApplicationId() { return applicationId; }
  public UUID getReferralCaseId() { return referralCaseId; }
  public UUID getAnalystId() { return analystId; }
  public DecisionSource getDecisionSource() { return decisionSource; }
  public DecisionOutcome getOutcome() { return outcome; }
  public Instant getDecidedAt() { return decidedAt; }
  public UUID getRulesetVersionId() { return rulesetVersionId; }
  public UUID getVulnerabilityReviewId() { return vulnerabilityReviewId; }
  public boolean isBasicAccountOffered() { return basicAccountOffered; }
  public String getDecisionEvidence() { return decisionEvidence; }
  public String getCurrentMarker() { return currentMarker; }
  public String getCorrelationId() { return correlationId; }
}
