package com.onboarding.account.dto.identity;

import com.onboarding.account.model.LifecycleState;
import java.util.List;
import java.util.UUID;

public record IdentityStatusResponse(
    UUID applicationId, LifecycleState applicationState, IdentityVerificationResponse verification,
    List<IdentityDocumentResponse> documents, BiometricEnrollmentReferenceResponse biometric) {}
