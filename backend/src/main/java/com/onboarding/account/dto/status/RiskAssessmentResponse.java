package com.onboarding.account.dto.status;

import com.onboarding.account.model.RiskRating;
import java.time.Instant;
import java.util.UUID;

public record RiskAssessmentResponse(
    UUID id, RiskRating riskRating, Integer riskScore, boolean requiresEdd, Instant assessedAt) {}
