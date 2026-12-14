package com.onboarding.account.dto.application;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

public record AddressInput(
    @NotBlank @Size(max = 120) String addressLine1,
    @Size(max = 120) String addressLine2,
    @NotBlank @Size(max = 80) String townCity,
    @Size(max = 80) String region,
    @NotBlank @Size(max = 12) String postcode,
    @NotBlank @Size(min = 2, max = 2) String countryCode,
    @NotNull LocalDate residentFrom,
    LocalDate residentTo,
    @NotNull Boolean isCurrent) {}
