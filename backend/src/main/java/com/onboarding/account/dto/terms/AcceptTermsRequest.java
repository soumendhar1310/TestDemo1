package com.onboarding.account.dto.terms;

import com.onboarding.account.model.ConsentChannel;
import jakarta.validation.constraints.NotNull;
import java.util.List;
import java.util.UUID;

public record AcceptTermsRequest(
    @NotNull UUID termsVersionId, @NotNull Boolean termsAccepted, @NotNull List<UUID> acceptedDisclosureVersionIds,
    @NotNull Boolean marketingOptIn, @NotNull ConsentChannel channel) {}
