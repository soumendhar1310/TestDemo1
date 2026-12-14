package com.onboarding.account.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/** Revocable session row backing a signed JWT. Only the SHA-256 token hash is stored. */
@Entity
@Table(name = "session")
public class AuthSession extends BaseEntity {

  @Column(name = "user_id", nullable = false)
  private UUID userId;

  @Column(name = "token_hash", length = 64, nullable = false)
  private String tokenHash;

  @Column(name = "issued_at", nullable = false)
  private Instant issuedAt;

  @Column(name = "expires_at", nullable = false)
  private Instant expiresAt;

  @Column(name = "last_activity_at", nullable = false)
  private Instant lastActivityAt;

  @Column(name = "revoked_at")
  private Instant revokedAt;

  @Column(name = "client_address", length = 64)
  private String clientAddress;

  @Column(name = "correlation_id", length = 64)
  private String correlationId;

  protected AuthSession() {
    // JPA
  }

  public AuthSession(UUID id, UUID userId, String tokenHash, Instant issuedAt, Instant expiresAt,
      String clientAddress, String correlationId) {
    super(id);
    this.userId = userId;
    this.tokenHash = tokenHash;
    this.issuedAt = issuedAt;
    this.expiresAt = expiresAt;
    this.lastActivityAt = issuedAt;
    this.clientAddress = clientAddress;
    this.correlationId = correlationId;
  }

  public void revoke(Instant at) {
    if (revokedAt == null) {
      revokedAt = at;
    }
  }

  public void touch(Instant at) {
    this.lastActivityAt = at;
  }

  public UUID getUserId() { return userId; }
  public String getTokenHash() { return tokenHash; }
  public Instant getIssuedAt() { return issuedAt; }
  public Instant getExpiresAt() { return expiresAt; }
  public Instant getLastActivityAt() { return lastActivityAt; }
  public Instant getRevokedAt() { return revokedAt; }
  public String getClientAddress() { return clientAddress; }
  public String getCorrelationId() { return correlationId; }
}
