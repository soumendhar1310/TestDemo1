package com.onboarding.account.dto.product;

import com.onboarding.account.model.ProductType;
import java.time.Instant;
import java.util.UUID;

/** A product with the rate and access terms shown before an application starts. */
public record ProductResponse(
    UUID id, String productCode, ProductType productType, String displayName, String summaryText,
    String rateDescription, Integer rateBasisPoints, String accessTermsText, boolean isActive,
    Instant effectiveFrom, Instant effectiveTo) {}
