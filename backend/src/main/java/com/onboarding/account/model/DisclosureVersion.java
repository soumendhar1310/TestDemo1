package com.onboarding.account.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.time.LocalDate;
import java.util.UUID;

/** A Consumer Duty or product-information disclosure, versioned per product. */
@Entity
@Table(name = "disclosure_version")
public class DisclosureVersion extends BaseEntity {

  @Column(name = "product_id", nullable = false)
  private UUID productId;

  @Enumerated(EnumType.STRING)
  @Column(name = "disclosure_kind", length = 24, nullable = false)
  private DisclosureKind disclosureKind;

  @Column(name = "title", length = 200, nullable = false)
  private String title;

  @Column(name = "version_label", length = 32, nullable = false)
  private String versionLabel;

  @Column(name = "effective_from", nullable = false)
  private LocalDate effectiveFrom;

  @Column(name = "effective_to")
  private LocalDate effectiveTo;

  @Column(name = "artifact_reference", length = 200, nullable = false)
  private String artifactReference;

  protected DisclosureVersion() {
    // JPA
  }

  public DisclosureVersion(UUID id, UUID productId, DisclosureKind kind, String title, String versionLabel,
      LocalDate effectiveFrom, String artifactReference) {
    super(id);
    this.productId = productId;
    this.disclosureKind = kind;
    this.title = title;
    this.versionLabel = versionLabel;
    this.effectiveFrom = effectiveFrom;
    this.artifactReference = artifactReference;
  }

  public UUID getProductId() { return productId; }
  public DisclosureKind getDisclosureKind() { return disclosureKind; }
  public String getTitle() { return title; }
  public String getVersionLabel() { return versionLabel; }
  public LocalDate getEffectiveFrom() { return effectiveFrom; }
  public LocalDate getEffectiveTo() { return effectiveTo; }
  public String getArtifactReference() { return artifactReference; }
}
