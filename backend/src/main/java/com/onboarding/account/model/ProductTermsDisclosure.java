package com.onboarding.account.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.util.UUID;

/** Links a terms version to the disclosures shown with it, in display order. */
@Entity
@Table(name = "product_terms_disclosure")
public class ProductTermsDisclosure extends BaseEntity {

  @Column(name = "terms_version_id", nullable = false)
  private UUID termsVersionId;

  @Column(name = "disclosure_version_id", nullable = false)
  private UUID disclosureVersionId;

  @Column(name = "display_order", nullable = false)
  private int displayOrder;

  @Column(name = "is_required", nullable = false)
  private boolean required;

  protected ProductTermsDisclosure() {
    // JPA
  }

  public ProductTermsDisclosure(UUID id, UUID termsVersionId, UUID disclosureVersionId, int displayOrder,
      boolean required) {
    super(id);
    this.termsVersionId = termsVersionId;
    this.disclosureVersionId = disclosureVersionId;
    this.displayOrder = displayOrder;
    this.required = required;
  }

  public UUID getTermsVersionId() { return termsVersionId; }
  public UUID getDisclosureVersionId() { return disclosureVersionId; }
  public int getDisplayOrder() { return displayOrder; }
  public boolean isRequired() { return required; }
}
