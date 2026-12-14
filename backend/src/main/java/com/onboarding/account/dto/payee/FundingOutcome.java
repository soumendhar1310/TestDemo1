package com.onboarding.account.dto.payee;

public record FundingOutcome(
    FundingSourceResponse body, boolean replayed) {}
