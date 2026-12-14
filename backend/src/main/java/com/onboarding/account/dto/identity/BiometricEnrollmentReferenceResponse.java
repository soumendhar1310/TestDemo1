package com.onboarding.account.dto.identity;

import com.onboarding.account.model.EnrolmentStatus;
import java.time.Instant;
import java.util.UUID;

public record BiometricEnrollmentReferenceResponse(
    UUID id, UUID applicantId, EnrolmentStatus enrolmentStatus, String secureStoreReference, Instant recordedAt) {}
