package com.onboarding.account.dto.payee;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record SubmitFundingRequest(
    @NotNull @Min(0) Long amountMinor, @NotBlank @Size(min = 3, max = 3) String currencyCode,
    @Size(max = 120) String paymentReference) {}
