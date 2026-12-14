package com.onboarding.account.dto.terms;

import com.onboarding.account.model.ConsentChannel;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record ConsentRecordResponse(
    UUID id, UUID applicationId, UUID termsVersionId, Instant consentedAt, boolean termsAccepted,
    boolean marketingOptIn, ConsentChannel channel, List<ConsentEvidenceResponse> evidence) {}
