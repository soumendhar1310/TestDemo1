package com.onboarding.account.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/** Biometric enrolment status and a pointer to the external secure store. No template is ever held here. */
@Entity
@Table(name = "biometric_enrollment_reference")
public class BiometricEnrollmentReference extends BaseEntity {

  @Column(name = "applicant_id", nullable = false)
  private UUID applicantId;

  @Enumerated(EnumType.STRING)
  @Column(name = "enrolment_status", length = 12, nullable = false)
  private EnrolmentStatus enrolmentStatus;

  @Column(name = "secure_store_reference", length = 200)
  private String secureStoreReference;

  @Column(name = "recorded_at", nullable = false)
  private Instant recordedAt;

  protected BiometricEnrollmentReference() {
    // JPA
  }

  public BiometricEnrollmentReference(UUID id, UUID applicantId, EnrolmentStatus status, String reference,
      Instant recordedAt) {
    super(id);
    this.applicantId = applicantId;
    this.enrolmentStatus = status;
    this.secureStoreReference = reference;
    this.recordedAt = recordedAt;
  }

  public void replace(EnrolmentStatus status, String reference, Instant at) {
    this.enrolmentStatus = status;
    this.secureStoreReference = reference;
    this.recordedAt = at;
  }

  public UUID getApplicantId() { return applicantId; }
  public EnrolmentStatus getEnrolmentStatus() { return enrolmentStatus; }
  public String getSecureStoreReference() { return secureStoreReference; }
  public Instant getRecordedAt() { return recordedAt; }
}
