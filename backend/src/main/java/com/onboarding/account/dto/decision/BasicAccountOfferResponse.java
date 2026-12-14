package com.onboarding.account.dto.decision;

import com.onboarding.account.model.OfferStatus;
import java.time.Instant;
import java.util.UUID;

public record BasicAccountOfferResponse(
    UUID id, UUID basicProductId, OfferStatus offerStatus, Instant offeredAt, Instant respondedAt) {}
