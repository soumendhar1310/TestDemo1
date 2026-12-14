package com.onboarding.account.dto.application;

import java.time.Instant;

public record EligibilityOutcome(boolean isEligible, boolean basicAccountEligible, String outcomeReasonCode,
    String rulesetVersionLabel, Instant assessedAt) {}
