package com.onboarding.account.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.util.UUID;

/** Plain-language reason for a decline. */
@Entity
@Table(name = "decline_reason")
public class DeclineReason extends BaseEntity {

  @Column(name = "decision_id", nullable = false)
  private UUID decisionId;

  @Column(name = "reason_text", length = 500, nullable = false)
  private String reasonText;

  @Column(name = "display_order", nullable = false)
  private int displayOrder;

  @Column(name = "reason_code", length = 60)
  private String reasonCode;

  protected DeclineReason() {
    // JPA
  }

  public DeclineReason(UUID id, UUID decisionId, String reasonText, int displayOrder, String reasonCode) {
    super(id);
    this.decisionId = decisionId;
    this.reasonText = reasonText;
    this.displayOrder = displayOrder;
    this.reasonCode = reasonCode;
  }


  public UUID getDecisionId() { return decisionId; }
  public String getReasonText() { return reasonText; }
  public int getDisplayOrder() { return displayOrder; }
  public String getReasonCode() { return reasonCode; }
}
