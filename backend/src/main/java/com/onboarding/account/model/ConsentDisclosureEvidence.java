package com.onboarding.account.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/** Presentation and acceptance evidence for one disclosure. */
@Entity
@Table(name = "consent_disclosure_evidence")
public class ConsentDisclosureEvidence extends BaseEntity {

  @Column(name = "consent_id", nullable = false)
  private UUID consentId;

  @Column(name = "disclosure_version_id", nullable = false)
  private UUID disclosureVersionId;

  @Column(name = "presented_at", nullable = false)
  private Instant presentedAt;

  @Column(name = "accepted_at")
  private Instant acceptedAt;

  @Enumerated(EnumType.STRING)
  @Column(name = "acceptance_outcome", length = 10, nullable = false)
  private AcceptanceOutcome acceptanceOutcome;

  @Column(name = "evidence_reference", length = 200)
  private String evidenceReference;

  protected ConsentDisclosureEvidence() {
    // JPA
  }

  public ConsentDisclosureEvidence(UUID id, UUID consentId, UUID disclosureVersionId, Instant presentedAt, Instant acceptedAt, AcceptanceOutcome acceptanceOutcome, String evidenceReference) {
    super(id);
    this.consentId = consentId;
    this.disclosureVersionId = disclosureVersionId;
    this.presentedAt = presentedAt;
    this.acceptedAt = acceptedAt;
    this.acceptanceOutcome = acceptanceOutcome;
    this.evidenceReference = evidenceReference;
  }


  public UUID getConsentId() { return consentId; }
  public UUID getDisclosureVersionId() { return disclosureVersionId; }
  public Instant getPresentedAt() { return presentedAt; }
  public Instant getAcceptedAt() { return acceptedAt; }
  public AcceptanceOutcome getAcceptanceOutcome() { return acceptanceOutcome; }
  public String getEvidenceReference() { return evidenceReference; }
}
