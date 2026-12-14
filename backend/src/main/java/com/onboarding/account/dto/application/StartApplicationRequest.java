package com.onboarding.account.dto.application;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.util.UUID;

public record StartApplicationRequest(@NotNull UUID productId, @Valid RegistrationInput registration) {}
