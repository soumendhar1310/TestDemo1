package com.onboarding.account.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/** Declared income (minor units plus currency) and source of funds. Only a consent reference, no bank data. */
@Entity
@Table(name = "income_source_of_funds")
public class IncomeSourceOfFunds extends BaseEntity {

  @Column(name = "application_id", nullable = false)
  private UUID applicationId;

  @Column(name = "annual_income_minor", nullable = false)
  private long annualIncomeMinor;

  @Column(name = "currency_code", length = 3, nullable = false)
  private String currencyCode;

  @Column(name = "source_of_funds_category", length = 40, nullable = false)
  private String sourceOfFundsCategory;

  @Column(name = "source_of_funds_text", length = 500)
  private String sourceOfFundsText;

  @Column(name = "open_banking_consent_reference", length = 120)
  private String openBankingConsentReference;

  @Column(name = "declared_at", nullable = false)
  private Instant declaredAt;

  protected IncomeSourceOfFunds() {
    // JPA
  }

  public IncomeSourceOfFunds(UUID id, UUID applicationId, long annualIncomeMinor, String currencyCode,
      String sourceOfFundsCategory, String sourceOfFundsText, String openBankingConsentReference, Instant declaredAt) {
    super(id);
    this.applicationId = applicationId;
    this.annualIncomeMinor = annualIncomeMinor;
    this.currencyCode = currencyCode;
    this.sourceOfFundsCategory = sourceOfFundsCategory;
    this.sourceOfFundsText = sourceOfFundsText;
    this.openBankingConsentReference = openBankingConsentReference;
    this.declaredAt = declaredAt;
  }

  public UUID getApplicationId() { return applicationId; }
  public long getAnnualIncomeMinor() { return annualIncomeMinor; }
  public String getCurrencyCode() { return currencyCode; }
  public String getSourceOfFundsCategory() { return sourceOfFundsCategory; }
  public String getSourceOfFundsText() { return sourceOfFundsText; }
  public String getOpenBankingConsentReference() { return openBankingConsentReference; }
  public Instant getDeclaredAt() { return declaredAt; }
}
