package com.onboarding.account.dto.identity;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Digits only, 6 to 12 long (the digit rule is checked by the service). Never logged or stored in clear. */
public record SetPasscodeRequest(@NotNull @Size(min = 6, max = 12) String passcode) {}
