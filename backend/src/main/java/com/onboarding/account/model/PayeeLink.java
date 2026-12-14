package com.onboarding.account.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/** Links a payee after a recorded Confirmation of Payee result. */
@Entity
@Table(name = "payee_link")
public class PayeeLink extends BaseEntity {

  @Column(name = "application_id", nullable = false)
  private UUID applicationId;

  @Column(name = "payee_id", nullable = false)
  private UUID payeeId;

  @Column(name = "cop_result_id", nullable = false)
  private UUID copResultId;

  @Column(name = "linked_at", nullable = false)
  private Instant linkedAt;

  protected PayeeLink() {
    // JPA
  }

  public PayeeLink(UUID id, UUID applicationId, UUID payeeId, UUID copResultId, Instant linkedAt) {
    super(id);
    this.applicationId = applicationId;
    this.payeeId = payeeId;
    this.copResultId = copResultId;
    this.linkedAt = linkedAt;
  }


  public UUID getApplicationId() { return applicationId; }
  public UUID getPayeeId() { return payeeId; }
  public UUID getCopResultId() { return copResultId; }
  public Instant getLinkedAt() { return linkedAt; }
}
