package com.onboarding.account.dto.terms;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record CurrentTermsResponse(
    UUID termsVersionId, UUID productId, String versionNumber, LocalDate effectiveFrom, LocalDate effectiveTo,
    String termsArtifactReference, List<DisclosureRef> disclosures) {}
