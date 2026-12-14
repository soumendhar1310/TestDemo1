package com.onboarding.account.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/** Acceptance of one terms version. Marketing is stored separately and never gates opening. */
@Entity
@Table(name = "consent_record")
public class ConsentRecord extends BaseEntity {

  @Column(name = "application_id", nullable = false)
  private UUID applicationId;

  @Column(name = "terms_version_id", nullable = false)
  private UUID termsVersionId;

  @Column(name = "consented_at", nullable = false)
  private Instant consentedAt;

  @Column(name = "terms_accepted", nullable = false)
  private boolean termsAccepted;

  @Column(name = "marketing_opt_in", nullable = false)
  private boolean marketingOptIn;

  @Enumerated(EnumType.STRING)
  @Column(name = "channel", length = 16, nullable = false)
  private ConsentChannel channel;

  @Column(name = "evidence_hash", length = 64)
  private String evidenceHash;

  @Column(name = "current_marker", length = 7)
  private String currentMarker;

  @Column(name = "correlation_id", length = 64)
  private String correlationId;

  protected ConsentRecord() {
    // JPA
  }

  public ConsentRecord(UUID id, UUID applicationId, UUID termsVersionId, Instant consentedAt, boolean termsAccepted, boolean marketingOptIn, ConsentChannel channel, String evidenceHash, String correlationId) {
    super(id);
    this.applicationId = applicationId;
    this.termsVersionId = termsVersionId;
    this.consentedAt = consentedAt;
    this.termsAccepted = termsAccepted;
    this.marketingOptIn = marketingOptIn;
    this.channel = channel;
    this.evidenceHash = evidenceHash;
    this.currentMarker = CURRENT;
    this.correlationId = correlationId;
  }

  public static final String CURRENT = "CURRENT";

  public void retire() {
    this.currentMarker = null;
  }

  public UUID getApplicationId() { return applicationId; }
  public UUID getTermsVersionId() { return termsVersionId; }
  public Instant getConsentedAt() { return consentedAt; }
  public boolean isTermsAccepted() { return termsAccepted; }
  public boolean isMarketingOptIn() { return marketingOptIn; }
  public ConsentChannel getChannel() { return channel; }
  public String getEvidenceHash() { return evidenceHash; }
  public String getCurrentMarker() { return currentMarker; }
  public String getCorrelationId() { return correlationId; }
}
