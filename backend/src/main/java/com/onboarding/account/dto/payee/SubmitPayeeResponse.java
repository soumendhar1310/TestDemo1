package com.onboarding.account.dto.payee;

public record SubmitPayeeResponse(
    PayeeResponse payee, boolean linked) {}
