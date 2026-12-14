package com.onboarding.account.dto.payee;

import com.onboarding.account.model.PayeeStatus;
import java.time.Instant;
import java.util.UUID;

public record PayeeResponse(
    UUID id, UUID applicationId, String payeeName, String maskedAccountValue, PayeeStatus payeeStatus,
    Instant suppliedAt, boolean linked, Instant linkedAt, CopResultResponse copResult) {}
