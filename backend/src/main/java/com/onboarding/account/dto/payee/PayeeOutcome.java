package com.onboarding.account.dto.payee;

public record PayeeOutcome(
    SubmitPayeeResponse body, boolean replayed) {}
