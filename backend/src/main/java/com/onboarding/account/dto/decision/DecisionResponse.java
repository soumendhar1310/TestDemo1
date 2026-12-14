package com.onboarding.account.dto.decision;

import com.onboarding.account.model.DecisionOutcome;
import com.onboarding.account.model.DecisionSource;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record DecisionResponse(
    UUID id, UUID applicationId, UUID referralCaseId, DecisionSource decisionSource, UUID analystId,
    DecisionOutcome outcome, Instant decidedAt, boolean basicAccountOffered, List<DeclineReasonResponse> declineReasons,
    BasicAccountOfferResponse basicAccountOffer, UUID vulnerabilityReviewId) {}
