package com.onboarding.account.dto.payee;

import com.onboarding.account.model.FundingSourceType;
import com.onboarding.account.model.FundingStatus;
import java.time.Instant;
import java.util.UUID;

public record FundingSourceResponse(
    UUID id, UUID applicationId, FundingSourceType sourceType, long amountMinor, String currencyCode,
    String paymentReference, FundingStatus fundingStatus, Instant suppliedAt, Instant confirmedAt) {}
