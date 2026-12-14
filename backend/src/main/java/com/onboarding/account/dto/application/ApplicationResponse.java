package com.onboarding.account.dto.application;

import com.onboarding.account.model.LifecycleState;
import com.onboarding.account.model.MeaningfulStage;
import java.time.Instant;
import java.util.UUID;

public record ApplicationResponse(
    UUID id, String applicationReference, UUID applicantId, UUID productId, LifecycleState lifecycleState,
    Instant startedAt, Instant submittedAt, Instant lastResumedAt, Instant terminalAt,
    MeaningfulStage lastMeaningfulStage, long version) {}
