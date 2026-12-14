package com.onboarding.account.dto.decision;

public record DecideOutcome(
    DecideReferralResponse body, boolean replayed) {}
