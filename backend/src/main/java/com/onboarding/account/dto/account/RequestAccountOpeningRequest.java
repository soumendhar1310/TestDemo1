package com.onboarding.account.dto.account;

import jakarta.validation.constraints.NotNull;

public record RequestAccountOpeningRequest(
    @NotNull Long applicationVersion) {}
