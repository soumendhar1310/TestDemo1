package com.onboarding.account.dto.application;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.util.List;

public record SaveDetailsRequest(
    Long applicationVersion,
    @NotNull @Valid List<@Valid EligibilityAnswerInput> eligibilityAnswers,
    @NotNull @Valid PersonalDetailsInput personalDetails,
    @NotEmpty List<@Valid AddressInput> addresses,
    @NotNull @Valid IncomeInput income,
    @NotEmpty List<@Valid DeclarationInput> declarations) {}
