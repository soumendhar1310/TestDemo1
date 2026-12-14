package com.onboarding.account.dto.account;

import com.onboarding.account.model.IdentifierStatus;
import com.onboarding.account.model.IdentifierType;
import java.time.Instant;
import java.util.UUID;

public record AccountIdentifierResponse(
    UUID id, IdentifierType identifierType, String maskedValue, IdentifierStatus identifierStatus, Instant issuedAt) {}
