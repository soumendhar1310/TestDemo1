package com.onboarding.account.service;

import com.onboarding.account.model.AgentType;
import com.onboarding.account.model.IdentityVerification;
import com.onboarding.account.model.ReferralCase;
import com.onboarding.account.model.RiskAssessment;
import com.onboarding.account.repository.IdentityVerificationRepository;
import com.onboarding.account.repository.ReferralCaseRepository;
import com.onboarding.account.repository.RiskAssessmentRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** A plain-language summary of a referral case that cites each source it read. Advisory text only. */
@Component
public class ReferralSummaryAgent implements AdvisoryAgent {

  private final ReferralCaseRepository cases;
  private final IdentityVerificationRepository verifications;
  private final RiskAssessmentRepository risks;

  public ReferralSummaryAgent(ReferralCaseRepository cases, IdentityVerificationRepository verifications,
      RiskAssessmentRepository risks) {
    this.cases = cases;
    this.verifications = verifications;
    this.risks = risks;
  }

  @Override
  public AgentType type() {
    return AgentType.REFERRAL_SUMMARY;
  }

  @Override
  @Transactional(readOnly = true)
  public Output run(Context context) {
    ReferralCase c = cases.findById(context.caseId()).orElseThrow();
    String identity = verifications.findByApplicationIdAndCurrentMarker(c.getApplicationId(),
        IdentityVerification.CURRENT).map(v -> v.getVerificationResult().name()).orElse("not recorded");
    String risk = risks.findByApplicationIdAndCurrentMarker(c.getApplicationId(), RiskAssessment.CURRENT)
        .map(r -> r.getRiskRating().name()).orElse("not recorded");
    return new Output("Case " + c.getCaseReference() + " was raised for " + c.getTriggerType() + " and is "
        + c.getCaseStatus() + ". Identity: " + identity + ". Risk rating: " + risk
        + ". The decision is yours; this is advisory only.",
        "referral_case:" + c.getCaseReference() + "; identity_verification; risk_assessment",
        "case:" + c.getId());
  }
}
