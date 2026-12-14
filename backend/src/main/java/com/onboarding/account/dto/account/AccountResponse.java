package com.onboarding.account.dto.account;

import com.onboarding.account.model.AccountStatus;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record AccountResponse(
    UUID id, UUID applicationId, UUID productId, String coreBankingReference, AccountStatus accountStatus,
    Instant openedAt, List<AccountIdentifierResponse> identifiers) {}
