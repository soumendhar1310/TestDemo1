package com.onboarding.account.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/** Funding intent from a linked payee. Only the payment system confirms it. */
@Entity
@Table(name = "funding_source")
public class FundingSource extends BaseEntity {

  @Column(name = "application_id", nullable = false)
  private UUID applicationId;

  @Enumerated(EnumType.STRING)
  @Column(name = "source_type", length = 24, nullable = false)
  private FundingSourceType sourceType;

  @Column(name = "amount_minor", nullable = false)
  private long amountMinor;

  @Column(name = "currency_code", length = 3, nullable = false)
  private String currencyCode;

  @Column(name = "payment_reference", length = 120)
  private String paymentReference;

  @Enumerated(EnumType.STRING)
  @Column(name = "funding_status", length = 10, nullable = false)
  private FundingStatus fundingStatus;

  @Column(name = "supplied_at", nullable = false)
  private Instant suppliedAt;

  @Column(name = "confirmed_at")
  private Instant confirmedAt;

  @Column(name = "external_reference", length = 120)
  private String externalReference;

  protected FundingSource() {
    // JPA
  }

  public FundingSource(UUID id, UUID applicationId, long amountMinor, String currencyCode, String paymentReference, Instant suppliedAt) {
    super(id);
    this.applicationId = applicationId;
    this.sourceType = FundingSourceType.LINKED_PAYEE_TRANSFER;
    this.amountMinor = amountMinor;
    this.currencyCode = currencyCode;
    this.paymentReference = paymentReference;
    this.fundingStatus = FundingStatus.SUPPLIED;
    this.suppliedAt = suppliedAt;
  }


  public UUID getApplicationId() { return applicationId; }
  public FundingSourceType getSourceType() { return sourceType; }
  public long getAmountMinor() { return amountMinor; }
  public String getCurrencyCode() { return currencyCode; }
  public String getPaymentReference() { return paymentReference; }
  public FundingStatus getFundingStatus() { return fundingStatus; }
  public Instant getSuppliedAt() { return suppliedAt; }
  public Instant getConfirmedAt() { return confirmedAt; }
  public String getExternalReference() { return externalReference; }
}
