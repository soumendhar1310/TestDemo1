package com.onboarding.account.dto.application;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

public record PersonalDetailsInput(
    @NotBlank @Size(max = 100) String givenName,
    @NotBlank @Size(max = 100) String familyName,
    @Size(max = 100) String preferredName,
    @NotNull LocalDate dateOfBirth,
    @NotBlank @Size(max = 40) String phone) {}
