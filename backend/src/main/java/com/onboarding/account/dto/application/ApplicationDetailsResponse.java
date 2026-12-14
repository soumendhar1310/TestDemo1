package com.onboarding.account.dto.application;

import java.util.List;
import java.util.UUID;

public record ApplicationDetailsResponse(
    UUID applicationId, PersonalDetailsInput personalDetails, List<AddressInput> addresses, IncomeInput income,
    List<DeclarationInput> declarations, EligibilityOutcome eligibility,
    List<VulnerabilityMarkerResponse> supportNeeds) {}
