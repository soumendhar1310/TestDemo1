package com.onboarding.account.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/** Basic bank account offered with an eligible decline. */
@Entity
@Table(name = "basic_account_offer")
public class BasicAccountOffer extends BaseEntity {

  @Column(name = "decision_id", nullable = false)
  private UUID decisionId;

  @Column(name = "basic_product_id", nullable = false)
  private UUID basicProductId;

  @Enumerated(EnumType.STRING)
  @Column(name = "offer_status", length = 10, nullable = false)
  private OfferStatus offerStatus;

  @Column(name = "offered_at", nullable = false)
  private Instant offeredAt;

  @Column(name = "responded_at")
  private Instant respondedAt;

  protected BasicAccountOffer() {
    // JPA
  }

  public BasicAccountOffer(UUID id, UUID decisionId, UUID basicProductId, OfferStatus offerStatus, Instant offeredAt) {
    super(id);
    this.decisionId = decisionId;
    this.basicProductId = basicProductId;
    this.offerStatus = offerStatus;
    this.offeredAt = offeredAt;
  }


  public UUID getDecisionId() { return decisionId; }
  public UUID getBasicProductId() { return basicProductId; }
  public OfferStatus getOfferStatus() { return offerStatus; }
  public Instant getOfferedAt() { return offeredAt; }
  public Instant getRespondedAt() { return respondedAt; }
}
