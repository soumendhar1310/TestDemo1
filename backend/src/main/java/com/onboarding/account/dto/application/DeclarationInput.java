package com.onboarding.account.dto.application;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record DeclarationInput(
    @NotBlank @Size(max = 60) String declarationType,
    @NotBlank @Size(max = 32) String declarationVersion,
    @NotNull Boolean isAffirmed) {}
