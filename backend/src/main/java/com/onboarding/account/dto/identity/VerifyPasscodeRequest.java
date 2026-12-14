package com.onboarding.account.dto.identity;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record VerifyPasscodeRequest(@NotNull @Size(min = 6, max = 12) String passcode) {}
