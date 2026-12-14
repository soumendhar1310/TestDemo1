package com.onboarding.account.dto.terms;

public record ConsentOutcome(
    ConsentRecordResponse body, boolean replayed) {}
