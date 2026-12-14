package com.onboarding.account.dto.identity;

import com.onboarding.account.model.IdentityMethod;
import com.onboarding.account.model.IdentityResult;
import java.time.Instant;
import java.util.UUID;

public record IdentityVerificationResponse(
    UUID id, UUID applicationId, IdentityResult verificationResult, Instant verifiedAt, IdentityMethod method,
    String providerReference, String failureClassification) {}
