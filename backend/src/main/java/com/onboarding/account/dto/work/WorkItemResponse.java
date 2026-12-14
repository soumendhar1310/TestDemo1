package com.onboarding.account.dto.work;

import java.time.Instant;
import java.util.UUID;

public record WorkItemResponse(
    UUID id, String workType, String workStatus, UUID applicationId, UUID referralCaseId, Long applicationEventId,
    int attemptCount, int maxAttempts, Instant nextAttemptAt, String lastErrorCode, String correlationId) {}
