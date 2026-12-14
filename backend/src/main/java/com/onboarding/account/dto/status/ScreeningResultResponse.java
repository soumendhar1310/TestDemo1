package com.onboarding.account.dto.status;

import com.onboarding.account.model.MatchOutcome;
import com.onboarding.account.model.ScreeningResultStatus;
import com.onboarding.account.model.ScreeningType;
import java.time.Instant;
import java.util.UUID;

public record ScreeningResultResponse(
    UUID id, ScreeningType screeningType, MatchOutcome matchOutcome, ScreeningResultStatus resultStatus,
    String providerReference, Instant screenedAt) {}
