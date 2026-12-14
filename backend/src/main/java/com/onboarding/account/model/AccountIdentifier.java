package com.onboarding.account.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/** Sort code or account number issued by core banking. Only the masked form leaves the service. */
@Entity
@Table(name = "account_identifier")
public class AccountIdentifier extends BaseEntity {

  @Column(name = "account_id", nullable = false)
  private UUID accountId;

  @Enumerated(EnumType.STRING)
  @Column(name = "identifier_type", length = 16, nullable = false)
  private IdentifierType identifierType;

  @Column(name = "protected_value", length = 200, nullable = false)
  private String protectedValue;

  @Column(name = "masked_value", length = 40, nullable = false)
  private String maskedValue;

  @Enumerated(EnumType.STRING)
  @Column(name = "identifier_status", length = 8, nullable = false)
  private IdentifierStatus identifierStatus;

  @Column(name = "issued_at", nullable = false)
  private Instant issuedAt;

  protected AccountIdentifier() {
    // JPA
  }

  public AccountIdentifier(UUID id, UUID accountId, IdentifierType identifierType, String protectedValue, String maskedValue, Instant issuedAt) {
    super(id);
    this.accountId = accountId;
    this.identifierType = identifierType;
    this.protectedValue = protectedValue;
    this.maskedValue = maskedValue;
    this.identifierStatus = IdentifierStatus.ISSUED;
    this.issuedAt = issuedAt;
  }


  public UUID getAccountId() { return accountId; }
  public IdentifierType getIdentifierType() { return identifierType; }
  public String getProtectedValue() { return protectedValue; }
  public String getMaskedValue() { return maskedValue; }
  public IdentifierStatus getIdentifierStatus() { return identifierStatus; }
  public Instant getIssuedAt() { return issuedAt; }
}
