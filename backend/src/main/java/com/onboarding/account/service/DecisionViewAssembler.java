package com.onboarding.account.service;

import com.onboarding.account.dto.decision.BasicAccountOfferResponse;
import com.onboarding.account.dto.decision.DeclineReasonResponse;
import com.onboarding.account.dto.decision.DecisionResponse;
import com.onboarding.account.model.OnboardingDecision;
import com.onboarding.account.repository.BasicAccountOfferRepository;
import com.onboarding.account.repository.DeclineReasonRepository;
import java.util.List;
import org.springframework.stereotype.Component;

/** Builds the decision DTO. The applicant view omits the analyst, the decision source and the review. */
@Component
public class DecisionViewAssembler {

  private final DeclineReasonRepository reasons;
  private final BasicAccountOfferRepository offers;

  public DecisionViewAssembler(DeclineReasonRepository reasons, BasicAccountOfferRepository offers) {
    this.reasons = reasons;
    this.offers = offers;
  }

  public DecisionResponse view(OnboardingDecision d, boolean applicantView) {
    List<DeclineReasonResponse> texts = reasons.findByDecisionIdOrderByDisplayOrderAsc(d.getId()).stream()
        .map(r -> new DeclineReasonResponse(r.getId(), r.getReasonText(), r.getDisplayOrder(), r.getReasonCode()))
        .toList();
    BasicAccountOfferResponse offer = offers.findByDecisionId(d.getId())
        .map(o -> new BasicAccountOfferResponse(o.getId(), o.getBasicProductId(), o.getOfferStatus(),
            o.getOfferedAt(), o.getRespondedAt()))
        .orElse(null);
    return new DecisionResponse(d.getId(), d.getApplicationId(), d.getReferralCaseId(),
        applicantView ? null : d.getDecisionSource(), applicantView ? null : d.getAnalystId(), d.getOutcome(),
        d.getDecidedAt(), d.isBasicAccountOffered(), texts, offer,
        applicantView ? null : d.getVulnerabilityReviewId());
  }
}
