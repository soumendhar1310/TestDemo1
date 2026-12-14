package com.onboarding.account.dto.terms;

import com.onboarding.account.model.DisclosureKind;
import java.util.UUID;

public record DisclosureRef(
    UUID disclosureVersionId, DisclosureKind disclosureKind, String title, String versionLabel, int displayOrder,
    boolean isRequired, String artifactReference) {}
