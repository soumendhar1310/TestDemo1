package com.onboarding.account.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/** Fallback identity document: type, expiry and a reference to the protected capture. Content is never stored. */
@Entity
@Table(name = "identity_document")
public class IdentityDocument extends BaseEntity {

  @Column(name = "identity_verification_id", nullable = false)
  private UUID identityVerificationId;

  @Enumerated(EnumType.STRING)
  @Column(name = "document_type", length = 20, nullable = false)
  private DocumentType documentType;

  @Column(name = "expiry_date", nullable = false)
  private LocalDate expiryDate;

  @Column(name = "capture_reference", length = 200)
  private String captureReference;

  @Enumerated(EnumType.STRING)
  @Column(name = "validation_status", length = 12, nullable = false)
  private DocumentValidationStatus validationStatus;

  @Column(name = "captured_at", nullable = false)
  private Instant capturedAt;

  protected IdentityDocument() {
    // JPA
  }

  public IdentityDocument(UUID id, UUID verificationId, DocumentType type, LocalDate expiryDate,
      String captureReference, DocumentValidationStatus status, Instant capturedAt) {
    super(id);
    this.identityVerificationId = verificationId;
    this.documentType = type;
    this.expiryDate = expiryDate;
    this.captureReference = captureReference;
    this.validationStatus = status;
    this.capturedAt = capturedAt;
  }

  public void validated(DocumentValidationStatus status) {
    this.validationStatus = status;
  }

  public UUID getIdentityVerificationId() { return identityVerificationId; }
  public DocumentType getDocumentType() { return documentType; }
  public LocalDate getExpiryDate() { return expiryDate; }
  public String getCaptureReference() { return captureReference; }
  public DocumentValidationStatus getValidationStatus() { return validationStatus; }
  public Instant getCapturedAt() { return capturedAt; }
}
