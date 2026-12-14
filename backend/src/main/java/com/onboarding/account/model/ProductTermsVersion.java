package com.onboarding.account.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.time.LocalDate;
import java.util.UUID;

/** A version of a product's terms. Exactly one CURRENT row per product (uq_ptv_one_current). */
@Entity
@Table(name = "product_terms_version")
public class ProductTermsVersion extends BaseEntity {

  @Column(name = "product_id", nullable = false)
  private UUID productId;

  @Column(name = "version_number", length = 32, nullable = false)
  private String versionNumber;

  @Column(name = "effective_from", nullable = false)
  private LocalDate effectiveFrom;

  @Column(name = "effective_to")
  private LocalDate effectiveTo;

  @Column(name = "terms_artifact_reference", length = 200, nullable = false)
  private String termsArtifactReference;

  @Enumerated(EnumType.STRING)
  @Column(name = "terms_status", length = 8, nullable = false)
  private TermsStatus termsStatus;

  @Column(name = "current_marker", length = 7)
  private String currentMarker;

  protected ProductTermsVersion() {
    // JPA
  }

  public ProductTermsVersion(UUID id, UUID productId, String versionNumber, LocalDate effectiveFrom,
      String termsArtifactReference) {
    super(id);
    this.productId = productId;
    this.versionNumber = versionNumber;
    this.effectiveFrom = effectiveFrom;
    this.termsArtifactReference = termsArtifactReference;
    this.termsStatus = TermsStatus.CURRENT;
    this.currentMarker = "CURRENT";
  }

  public UUID getProductId() { return productId; }
  public String getVersionNumber() { return versionNumber; }
  public LocalDate getEffectiveFrom() { return effectiveFrom; }
  public LocalDate getEffectiveTo() { return effectiveTo; }
  public String getTermsArtifactReference() { return termsArtifactReference; }
  public TermsStatus getTermsStatus() { return termsStatus; }
  public String getCurrentMarker() { return currentMarker; }
}
