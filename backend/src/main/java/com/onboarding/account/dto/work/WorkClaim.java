package com.onboarding.account.dto.work;

import com.onboarding.account.model.WorkType;
import java.util.UUID;

/** What a handler needs to do its work; produced by a successful claim. */
public record WorkClaim(
    UUID id, WorkType workType, UUID applicationId, UUID referralCaseId, Long applicationEventId,
    int attemptCount, int maxAttempts, String payloadReference, String correlationId) {}
