package com.onboarding.account.dto.status;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Analyst-only evidence for the referral case detail. */
public record ScreeningEvidenceResponse(
    UUID applicationId, List<ScreeningResultResponse> results, RiskAssessmentResponse risk,
    Instant screeningCompletedAt) {}
