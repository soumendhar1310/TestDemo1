package com.onboarding.account.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/** A declaration the applicant affirmed (or not), versioned. Separate from terms consent. */
@Entity
@Table(name = "declaration")
public class Declaration extends BaseEntity {

  @Column(name = "application_id", nullable = false)
  private UUID applicationId;

  @Column(name = "declaration_type", length = 60, nullable = false)
  private String declarationType;

  @Column(name = "declaration_version", length = 32, nullable = false)
  private String declarationVersion;

  @Column(name = "is_affirmed", nullable = false)
  private boolean affirmed;

  @Column(name = "affirmed_at", nullable = false)
  private Instant affirmedAt;

  @Column(name = "evidence_reference", length = 200)
  private String evidenceReference;

  protected Declaration() {
    // JPA
  }

  public Declaration(UUID id, UUID applicationId, String declarationType, String declarationVersion,
      boolean affirmed, Instant affirmedAt) {
    super(id);
    this.applicationId = applicationId;
    this.declarationType = declarationType;
    this.declarationVersion = declarationVersion;
    this.affirmed = affirmed;
    this.affirmedAt = affirmedAt;
  }

  public UUID getApplicationId() { return applicationId; }
  public String getDeclarationType() { return declarationType; }
  public String getDeclarationVersion() { return declarationVersion; }
  public boolean isAffirmed() { return affirmed; }
  public Instant getAffirmedAt() { return affirmedAt; }
  public String getEvidenceReference() { return evidenceReference; }
}
