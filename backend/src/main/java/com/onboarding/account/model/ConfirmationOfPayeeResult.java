package com.onboarding.account.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/** Confirmation of Payee outcome, recorded before any link. */
@Entity
@Table(name = "confirmation_of_payee_result")
public class ConfirmationOfPayeeResult extends BaseEntity {

  @Column(name = "payee_id", nullable = false)
  private UUID payeeId;

  @Enumerated(EnumType.STRING)
  @Column(name = "result_status", length = 12, nullable = false)
  private CopResultStatus resultStatus;

  @Enumerated(EnumType.STRING)
  @Column(name = "match_classification", length = 12, nullable = false)
  private CopMatch matchClassification;

  @Column(name = "returned_at", nullable = false)
  private Instant returnedAt;

  @Column(name = "provider_reference", length = 120)
  private String providerReference;

  @Column(name = "correlation_id", length = 64)
  private String correlationId;

  @Column(name = "current_marker", length = 7)
  private String currentMarker;

  protected ConfirmationOfPayeeResult() {
    // JPA
  }

  public ConfirmationOfPayeeResult(UUID id, UUID payeeId, CopResultStatus resultStatus, CopMatch matchClassification, Instant returnedAt, String providerReference, String correlationId) {
    super(id);
    this.payeeId = payeeId;
    this.resultStatus = resultStatus;
    this.matchClassification = matchClassification;
    this.returnedAt = returnedAt;
    this.providerReference = providerReference;
    this.correlationId = correlationId;
    this.currentMarker = CURRENT;
  }

  public static final String CURRENT = "CURRENT";

  public void retire() {
    this.currentMarker = null;
  }

  public UUID getPayeeId() { return payeeId; }
  public CopResultStatus getResultStatus() { return resultStatus; }
  public CopMatch getMatchClassification() { return matchClassification; }
  public Instant getReturnedAt() { return returnedAt; }
  public String getProviderReference() { return providerReference; }
  public String getCorrelationId() { return correlationId; }
  public String getCurrentMarker() { return currentMarker; }
}
