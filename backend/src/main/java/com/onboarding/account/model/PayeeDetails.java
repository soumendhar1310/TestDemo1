package com.onboarding.account.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/** An external account nominated for funding. The raw value is never stored or returned. */
@Entity
@Table(name = "payee_details")
public class PayeeDetails extends BaseEntity {

  @Column(name = "application_id", nullable = false)
  private UUID applicationId;

  @Column(name = "payee_name", length = 140, nullable = false)
  private String payeeName;

  @Column(name = "protected_account_value", length = 200, nullable = false)
  private String protectedAccountValue;

  @Column(name = "masked_account_value", length = 40, nullable = false)
  private String maskedAccountValue;

  @Enumerated(EnumType.STRING)
  @Column(name = "payee_status", length = 10, nullable = false)
  private PayeeStatus payeeStatus;

  @Column(name = "supplied_at", nullable = false)
  private Instant suppliedAt;

  @Column(name = "gateway_reference", length = 120)
  private String gatewayReference;

  protected PayeeDetails() {
    // JPA
  }

  public PayeeDetails(UUID id, UUID applicationId, String payeeName, String protectedAccountValue, String maskedAccountValue, Instant suppliedAt) {
    super(id);
    this.applicationId = applicationId;
    this.payeeName = payeeName;
    this.protectedAccountValue = protectedAccountValue;
    this.maskedAccountValue = maskedAccountValue;
    this.payeeStatus = PayeeStatus.SUPPLIED;
    this.suppliedAt = suppliedAt;
  }

  public void checked(String gatewayRef) {
    this.payeeStatus = PayeeStatus.CHECKED;
    this.gatewayReference = gatewayRef;
  }

  public void linked() {
    this.payeeStatus = PayeeStatus.LINKED;
  }

  public UUID getApplicationId() { return applicationId; }
  public String getPayeeName() { return payeeName; }
  public String getProtectedAccountValue() { return protectedAccountValue; }
  public String getMaskedAccountValue() { return maskedAccountValue; }
  public PayeeStatus getPayeeStatus() { return payeeStatus; }
  public Instant getSuppliedAt() { return suppliedAt; }
  public String getGatewayReference() { return gatewayReference; }
}
