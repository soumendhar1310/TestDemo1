package com.onboarding.account.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/** Backend risk rating for an application. Never shown to the applicant. */
@Entity
@Table(name = "risk_assessment")
public class RiskAssessment extends BaseEntity {

  public static final String CURRENT = "CURRENT";

  @Column(name = "application_id", nullable = false)
  private UUID applicationId;

  @Enumerated(EnumType.STRING)
  @Column(name = "risk_rating", length = 8, nullable = false)
  private RiskRating riskRating;

  @Column(name = "risk_score")
  private Integer riskScore;

  @Column(name = "requires_edd", nullable = false)
  private boolean requiresEdd;

  @Column(name = "ruleset_version_id")
  private UUID rulesetVersionId;

  @Column(name = "run_reference", length = 64, nullable = false)
  private String runReference;

  @Column(name = "assessed_at", nullable = false)
  private Instant assessedAt;

  @Column(name = "evidence_reference", length = 200)
  private String evidenceReference;

  @Column(name = "current_marker", length = 7)
  private String currentMarker;

  protected RiskAssessment() {
    // JPA
  }

  public RiskAssessment(UUID id, UUID applicationId, RiskRating rating, Integer score, boolean requiresEdd,
      String runReference, Instant assessedAt, String evidenceReference) {
    super(id);
    this.applicationId = applicationId;
    this.riskRating = rating;
    this.riskScore = score;
    this.requiresEdd = requiresEdd;
    this.runReference = runReference;
    this.assessedAt = assessedAt;
    this.evidenceReference = evidenceReference;
    this.currentMarker = CURRENT;
  }

  public void retire() {
    this.currentMarker = null;
  }

  public UUID getApplicationId() { return applicationId; }
  public RiskRating getRiskRating() { return riskRating; }
  public Integer getRiskScore() { return riskScore; }
  public boolean isRequiresEdd() { return requiresEdd; }
  public UUID getRulesetVersionId() { return rulesetVersionId; }
  public String getRunReference() { return runReference; }
  public Instant getAssessedAt() { return assessedAt; }
  public String getEvidenceReference() { return evidenceReference; }
  public String getCurrentMarker() { return currentMarker; }
}
