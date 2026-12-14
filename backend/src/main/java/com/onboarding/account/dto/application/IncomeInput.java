package com.onboarding.account.dto.application;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record IncomeInput(
    @NotNull @Min(0) Long annualIncomeMinor,
    @NotBlank @Size(min = 3, max = 3) String currencyCode,
    @NotBlank @Size(max = 40) String sourceOfFundsCategory,
    @Size(max = 500) String sourceOfFundsText,
    @Size(max = 120) String openBankingConsentReference) {}
