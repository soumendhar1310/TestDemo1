package com.onboarding.account.dto.people;

import java.time.LocalDate;
import java.util.UUID;

public record ApplicantResponse(
    UUID id, String givenName, String familyName, String preferredName, LocalDate dateOfBirth, String email,
    String phone) {}
