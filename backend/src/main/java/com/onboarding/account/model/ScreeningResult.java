package com.onboarding.account.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/** One result per screening type and run. A re-run with the same run reference updates, never duplicates. */
@Entity
@Table(name = "screening_result")
public class ScreeningResult extends BaseEntity {

  @Column(name = "application_id", nullable = false)
  private UUID applicationId;

  @Enumerated(EnumType.STRING)
  @Column(name = "screening_type", length = 14, nullable = false)
  private ScreeningType screeningType;

  @Enumerated(EnumType.STRING)
  @Column(name = "match_outcome", length = 16, nullable = false)
  private MatchOutcome matchOutcome;

  @Enumerated(EnumType.STRING)
  @Column(name = "result_status", length = 10, nullable = false)
  private ScreeningResultStatus resultStatus;

  @Column(name = "provider_reference", length = 120)
  private String providerReference;

  @Column(name = "ruleset_version_id")
  private UUID rulesetVersionId;

  @Column(name = "screened_at", nullable = false)
  private Instant screenedAt;

  @Column(name = "run_reference", length = 64, nullable = false)
  private String runReference;

  @Column(name = "correlation_id", length = 64)
  private String correlationId;

  protected ScreeningResult() {
    // JPA
  }

  public ScreeningResult(UUID id, UUID applicationId, ScreeningType type, MatchOutcome outcome, String providerRef,
      Instant screenedAt, String runReference, String correlationId) {
    super(id);
    this.applicationId = applicationId;
    this.screeningType = type;
    this.runReference = runReference;
    this.correlationId = correlationId;
    apply(outcome, providerRef, screenedAt);
  }

  public final void apply(MatchOutcome outcome, String providerRef, Instant at) {
    this.matchOutcome = outcome;
    this.resultStatus = outcome == MatchOutcome.UNAVAILABLE ? ScreeningResultStatus.FAILED
        : ScreeningResultStatus.COMPLETED;
    this.providerReference = providerRef;
    this.screenedAt = at;
  }

  public UUID getApplicationId() { return applicationId; }
  public ScreeningType getScreeningType() { return screeningType; }
  public MatchOutcome getMatchOutcome() { return matchOutcome; }
  public ScreeningResultStatus getResultStatus() { return resultStatus; }
  public String getProviderReference() { return providerReference; }
  public UUID getRulesetVersionId() { return rulesetVersionId; }
  public Instant getScreenedAt() { return screenedAt; }
  public String getRunReference() { return runReference; }
  public String getCorrelationId() { return correlationId; }
}
