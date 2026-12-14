package com.onboarding.account.dto.terms;

import com.onboarding.account.model.AcceptanceOutcome;
import java.time.Instant;
import java.util.UUID;

public record ConsentEvidenceResponse(
    UUID id, UUID disclosureVersionId, Instant presentedAt, Instant acceptedAt, AcceptanceOutcome acceptanceOutcome) {}
