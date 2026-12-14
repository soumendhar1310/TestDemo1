package com.onboarding.account.dto.account;

import com.onboarding.account.model.GateCode;

public record GateResultResponse(
    GateCode gate, boolean passed, String reason) {}
