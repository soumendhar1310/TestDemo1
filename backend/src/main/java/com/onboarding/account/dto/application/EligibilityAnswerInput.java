package com.onboarding.account.dto.application;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record EligibilityAnswerInput(@NotBlank @Size(max = 60) String questionCode,
    @NotBlank @Size(max = 500) String answer) {}
