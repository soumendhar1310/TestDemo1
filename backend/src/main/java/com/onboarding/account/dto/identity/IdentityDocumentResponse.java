package com.onboarding.account.dto.identity;

import com.onboarding.account.model.DocumentType;
import com.onboarding.account.model.DocumentValidationStatus;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public record IdentityDocumentResponse(
    UUID id, UUID identityVerificationId, DocumentType documentType, LocalDate expiryDate, String captureReference,
    DocumentValidationStatus validationStatus, Instant capturedAt) {}
