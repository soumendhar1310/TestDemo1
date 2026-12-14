package com.onboarding.account.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/** Sign-in credential. Only bcrypt hashes are stored. */
@Entity
@Table(name = "user_credential")
public class UserCredential extends BaseEntity {

  @Column(name = "login_name", length = 254, nullable = false)
  private String loginName;

  @Enumerated(EnumType.STRING)
  @Column(name = "principal_type", length = 10, nullable = false)
  private PrincipalType principalType;

  @Column(name = "applicant_id")
  private UUID applicantId;

  @Column(name = "analyst_id")
  private UUID analystId;

  @Column(name = "password_hash", length = 100, nullable = false)
  private String passwordHash;

  @Column(name = "passcode_hash", length = 100)
  private String passcodeHash;

  @Column(name = "passcode_set_at")
  private Instant passcodeSetAt;

  @Enumerated(EnumType.STRING)
  @Column(name = "credential_status", length = 10, nullable = false)
  private CredentialStatus credentialStatus;

  protected UserCredential() {
    // JPA
  }

  private UserCredential(UUID id, String loginName, PrincipalType type, UUID applicantId, UUID analystId,
      String passwordHash) {
    super(id);
    this.loginName = loginName;
    this.principalType = type;
    this.applicantId = applicantId;
    this.analystId = analystId;
    this.passwordHash = passwordHash;
    this.credentialStatus = CredentialStatus.ACTIVE;
  }

  public static UserCredential forApplicant(UUID id, String loginName, UUID applicantId, String passwordHash) {
    return new UserCredential(id, loginName, PrincipalType.APPLICANT, applicantId, null, passwordHash);
  }

  public static UserCredential forAnalyst(UUID id, String loginName, UUID analystId, String passwordHash) {
    return new UserCredential(id, loginName, PrincipalType.ANALYST, null, analystId, passwordHash);
  }

  public void setPasscode(String hash, Instant at) {
    this.passcodeHash = hash;
    this.passcodeSetAt = at;
  }

  public void disable() {
    this.credentialStatus = CredentialStatus.DISABLED;
  }

  public boolean isActive() {
    return credentialStatus == CredentialStatus.ACTIVE;
  }

  public String getLoginName() { return loginName; }
  public PrincipalType getPrincipalType() { return principalType; }
  public UUID getApplicantId() { return applicantId; }
  public UUID getAnalystId() { return analystId; }
  public String getPasswordHash() { return passwordHash; }
  public String getPasscodeHash() { return passcodeHash; }
  public Instant getPasscodeSetAt() { return passcodeSetAt; }
  public CredentialStatus getCredentialStatus() { return credentialStatus; }
}
