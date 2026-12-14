package com.onboarding.account.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/** One applicant's application for one product. At most one non-terminal row per applicant and product. */
@Entity
@Table(name = "application")
public class Application extends BaseEntity {

  public static final String ACTIVE = "ACTIVE";

  @Column(name = "application_reference", length = 32, nullable = false)
  private String applicationReference;

  @Column(name = "applicant_id", nullable = false)
  private UUID applicantId;

  @Column(name = "product_id", nullable = false)
  private UUID productId;

  @Enumerated(EnumType.STRING)
  @Column(name = "lifecycle_state", length = 20, nullable = false)
  private LifecycleState lifecycleState;

  @Column(name = "active_marker", length = 6)
  private String activeMarker;

  @Column(name = "started_at", nullable = false)
  private Instant startedAt;

  @Column(name = "submitted_at")
  private Instant submittedAt;

  @Column(name = "last_resumed_at")
  private Instant lastResumedAt;

  @Column(name = "terminal_at")
  private Instant terminalAt;

  @Enumerated(EnumType.STRING)
  @Column(name = "last_meaningful_stage", length = 24)
  private MeaningfulStage lastMeaningfulStage;

  @Column(name = "resumption_token_hash", length = 64)
  private String resumptionTokenHash;

  @Column(name = "resumption_token_expires_at")
  private Instant resumptionTokenExpiresAt;

  @Column(name = "created_by", length = 64)
  private String createdBy;

  @Column(name = "updated_by", length = 64)
  private String updatedBy;

  protected Application() {
    // JPA
  }

  private Application(UUID id, String reference, UUID applicantId, UUID productId, Instant startedAt, String actor) {
    super(id);
    this.applicationReference = reference;
    this.applicantId = applicantId;
    this.productId = productId;
    this.lifecycleState = LifecycleState.STARTED;
    this.activeMarker = ACTIVE;
    this.startedAt = startedAt;
    this.lastMeaningfulStage = MeaningfulStage.DISCOVER;
    this.createdBy = actor;
    this.updatedBy = actor;
  }

  public static Application start(UUID id, String reference, UUID applicantId, UUID productId, Instant at,
      String actor) {
    return new Application(id, reference, applicantId, productId, at, actor);
  }

  /** Only {@code LifecycleStateMachine} calls this, after checking the transition is legal. */
  public void applyState(LifecycleState target, Instant at, String actor) {
    this.lifecycleState = target;
    if (target.isTerminal()) {
      this.activeMarker = null;
      this.terminalAt = at;
    }
    this.updatedBy = actor;
  }

  public void markStage(MeaningfulStage stage, String actor) {
    this.lastMeaningfulStage = stage;
    this.updatedBy = actor;
  }

  public void issueResumptionToken(String tokenHash, Instant expiresAt) {
    this.resumptionTokenHash = tokenHash;
    this.resumptionTokenExpiresAt = expiresAt;
  }

  public void resumedAt(Instant at, String actor) {
    this.lastResumedAt = at;
    this.updatedBy = actor;
  }

  public String getApplicationReference() { return applicationReference; }
  public UUID getApplicantId() { return applicantId; }
  public UUID getProductId() { return productId; }
  public LifecycleState getLifecycleState() { return lifecycleState; }
  public String getActiveMarker() { return activeMarker; }
  public Instant getStartedAt() { return startedAt; }
  public Instant getSubmittedAt() { return submittedAt; }
  public Instant getLastResumedAt() { return lastResumedAt; }
  public Instant getTerminalAt() { return terminalAt; }
  public MeaningfulStage getLastMeaningfulStage() { return lastMeaningfulStage; }
  public String getResumptionTokenHash() { return resumptionTokenHash; }
  public Instant getResumptionTokenExpiresAt() { return resumptionTokenExpiresAt; }
}
