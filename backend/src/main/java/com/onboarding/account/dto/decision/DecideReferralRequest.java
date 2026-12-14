package com.onboarding.account.dto.decision;

import com.onboarding.account.model.DecisionOutcome;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.UUID;

public record DecideReferralRequest(
    @NotNull DecisionOutcome outcome, @NotNull Long caseVersion, @Valid List<DeclineReasonInput> declineReasons,
    UUID vulnerabilityReviewId, @Size(max = 500) String decisionEvidence) {}
