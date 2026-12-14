package com.onboarding.account.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

/** Append-only login attempt log used for rate limiting. */
@Entity
@Table(name = "login_attempt")
public class LoginAttempt {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  @Column(name = "id")
  private Long id;

  @Column(name = "login_name", length = 254, nullable = false)
  private String loginName;

  @Column(name = "client_address", length = 64, nullable = false)
  private String clientAddress;

  @Column(name = "attempted_at", nullable = false)
  private Instant attemptedAt;

  @Enumerated(EnumType.STRING)
  @Column(name = "outcome", length = 12, nullable = false)
  private LoginOutcome outcome;

  @Column(name = "correlation_id", length = 64)
  private String correlationId;

  protected LoginAttempt() {
    // JPA
  }

  public LoginAttempt(String loginName, String clientAddress, Instant attemptedAt, LoginOutcome outcome,
      String correlationId) {
    this.loginName = loginName;
    this.clientAddress = clientAddress;
    this.attemptedAt = attemptedAt;
    this.outcome = outcome;
    this.correlationId = correlationId;
  }

  public Long getId() { return id; }
  public String getLoginName() { return loginName; }
  public String getClientAddress() { return clientAddress; }
  public Instant getAttemptedAt() { return attemptedAt; }
  public LoginOutcome getOutcome() { return outcome; }
  public String getCorrelationId() { return correlationId; }
}
