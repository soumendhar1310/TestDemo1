package com.onboarding.account.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/** Written only after authoritative core-banking success. */
@Entity
@Table(name = "account")
public class Account extends BaseEntity {

  @Column(name = "application_id", nullable = false)
  private UUID applicationId;

  @Column(name = "product_id", nullable = false)
  private UUID productId;

  @Column(name = "core_banking_reference", length = 120, nullable = false)
  private String coreBankingReference;

  @Enumerated(EnumType.STRING)
  @Column(name = "account_status", length = 8, nullable = false)
  private AccountStatus accountStatus;

  @Column(name = "opened_at", nullable = false)
  private Instant openedAt;

  @Column(name = "opening_idempotency_key", length = 100, nullable = false)
  private String openingIdempotencyKey;

  @Column(name = "correlation_id", length = 64)
  private String correlationId;

  @Column(name = "created_by", length = 64)
  private String createdBy;

  @Column(name = "updated_by", length = 64)
  private String updatedBy;

  protected Account() {
    // JPA
  }

  public Account(UUID id, UUID applicationId, UUID productId, String coreBankingReference, Instant openedAt, String openingIdempotencyKey, String correlationId, String createdBy) {
    super(id);
    this.applicationId = applicationId;
    this.productId = productId;
    this.coreBankingReference = coreBankingReference;
    this.accountStatus = AccountStatus.OPEN;
    this.openedAt = openedAt;
    this.openingIdempotencyKey = openingIdempotencyKey;
    this.correlationId = correlationId;
    this.createdBy = createdBy;
    this.updatedBy = createdBy;
  }


  public UUID getApplicationId() { return applicationId; }
  public UUID getProductId() { return productId; }
  public String getCoreBankingReference() { return coreBankingReference; }
  public AccountStatus getAccountStatus() { return accountStatus; }
  public Instant getOpenedAt() { return openedAt; }
  public String getOpeningIdempotencyKey() { return openingIdempotencyKey; }
  public String getCorrelationId() { return correlationId; }
  public String getCreatedBy() { return createdBy; }
  public String getUpdatedBy() { return updatedBy; }
}
