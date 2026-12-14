package com.onboarding.account.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/** One identity check for an application. A missing record is never a pass. */
@Entity
@Table(name = "identity_verification")
public class IdentityVerification extends BaseEntity {

  public static final String CURRENT = "CURRENT";

  @Column(name = "application_id", nullable = false)
  private UUID applicationId;

  @Enumerated(EnumType.STRING)
  @Column(name = "verification_result", length = 12, nullable = false)
  private IdentityResult verificationResult;

  @Column(name = "verified_at")
  private Instant verifiedAt;

  @Column(name = "provider_reference", length = 120)
  private String providerReference;

  @Column(name = "evidence_reference", length = 200)
  private String evidenceReference;

  @Column(name = "failure_classification", length = 60)
  private String failureClassification;

  @Enumerated(EnumType.STRING)
  @Column(name = "method", length = 12, nullable = false)
  private IdentityMethod method;

  @Column(name = "current_marker", length = 7)
  private String currentMarker;

  @Column(name = "correlation_id", length = 64)
  private String correlationId;

  protected IdentityVerification() {
    // JPA
  }

  public IdentityVerification(UUID id, UUID applicationId, IdentityResult result, Instant verifiedAt,
      IdentityMethod method, String correlationId) {
    super(id);
    this.applicationId = applicationId;
    this.verificationResult = result;
    this.verifiedAt = verifiedAt;
    this.method = method;
    this.currentMarker = CURRENT;
    this.correlationId = correlationId;
  }

  public void retire() {
    this.currentMarker = null;
  }

  public void useMethod(IdentityMethod newMethod) {
    this.method = newMethod;
  }

  public void record(IdentityResult result, Instant at, String providerRef, String evidenceRef,
      String failure) {
    this.verificationResult = result;
    this.verifiedAt = result == IdentityResult.PASSED ? at : null;
    this.providerReference = providerRef;
    this.evidenceReference = evidenceRef;
    this.failureClassification = failure;
  }

  public boolean isResolved() {
    return verificationResult == IdentityResult.PASSED || verificationResult == IdentityResult.FAILED;
  }

  public UUID getApplicationId() { return applicationId; }
  public IdentityResult getVerificationResult() { return verificationResult; }
  public Instant getVerifiedAt() { return verifiedAt; }
  public String getProviderReference() { return providerReference; }
  public String getEvidenceReference() { return evidenceReference; }
  public String getFailureClassification() { return failureClassification; }
  public IdentityMethod getMethod() { return method; }
  public String getCurrentMarker() { return currentMarker; }
  public String getCorrelationId() { return correlationId; }
}
