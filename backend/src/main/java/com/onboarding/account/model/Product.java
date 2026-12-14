package com.onboarding.account.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/** A product offered to applicants, with the rate and access terms shown before an application starts. */
@Entity
@Table(name = "product")
public class Product extends BaseEntity {

  @Column(name = "product_code", length = 40, nullable = false)
  private String productCode;

  @Enumerated(EnumType.STRING)
  @Column(name = "product_type", length = 16, nullable = false)
  private ProductType productType;

  @Column(name = "display_name", length = 120, nullable = false)
  private String displayName;

  @Column(name = "summary_text", length = 500)
  private String summaryText;

  @Column(name = "rate_description", length = 200)
  private String rateDescription;

  @Column(name = "rate_basis_points")
  private Integer rateBasisPoints;

  @Column(name = "access_terms_text", length = 500)
  private String accessTermsText;

  @Column(name = "is_active", nullable = false)
  private boolean active;

  @Column(name = "effective_from")
  private Instant effectiveFrom;

  @Column(name = "effective_to")
  private Instant effectiveTo;

  protected Product() {
    // JPA
  }

  public Product(UUID id, String productCode, ProductType productType, String displayName, String summaryText,
      String rateDescription, Integer rateBasisPoints, String accessTermsText, boolean active, Instant effectiveFrom) {
    super(id);
    this.productCode = productCode;
    this.productType = productType;
    this.displayName = displayName;
    this.summaryText = summaryText;
    this.rateDescription = rateDescription;
    this.rateBasisPoints = rateBasisPoints;
    this.accessTermsText = accessTermsText;
    this.active = active;
    this.effectiveFrom = effectiveFrom;
  }

  public String getProductCode() { return productCode; }
  public ProductType getProductType() { return productType; }
  public String getDisplayName() { return displayName; }
  public String getSummaryText() { return summaryText; }
  public String getRateDescription() { return rateDescription; }
  public Integer getRateBasisPoints() { return rateBasisPoints; }
  public String getAccessTermsText() { return accessTermsText; }
  public boolean isActive() { return active; }
  public Instant getEffectiveFrom() { return effectiveFrom; }
  public Instant getEffectiveTo() { return effectiveTo; }
}
