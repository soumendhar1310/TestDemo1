package com.onboarding.account.dto.payee;

import com.onboarding.account.model.CopMatch;
import com.onboarding.account.model.CopResultStatus;
import java.time.Instant;
import java.util.UUID;

public record CopResultResponse(
    UUID id, UUID payeeId, CopResultStatus resultStatus, CopMatch matchClassification, Instant returnedAt,
    String providerReference) {}
