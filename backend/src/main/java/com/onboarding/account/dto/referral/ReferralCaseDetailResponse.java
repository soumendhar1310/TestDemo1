package com.onboarding.account.dto.referral;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.onboarding.account.dto.application.ApplicationResponse;
import com.onboarding.account.dto.application.EligibilityOutcome;
import com.onboarding.account.dto.application.VulnerabilityMarkerResponse;
import com.onboarding.account.dto.decision.DecisionResponse;
import com.onboarding.account.dto.identity.IdentityVerificationResponse;
import com.onboarding.account.dto.status.ScreeningEvidenceResponse;
import java.util.List;

public record ReferralCaseDetailResponse(
    @JsonProperty("case") ReferralCaseSummary referralCase, ApplicationResponse application,
    IdentityVerificationResponse identity, ScreeningEvidenceResponse screening, EligibilityOutcome eligibility,
    List<ReferralAssignmentResponse> assignments, List<VulnerabilityMarkerResponse> supportNeeds,
    List<VulnerabilityReviewResponse> vulnerabilityReviews, List<DecisionResponse> decisions,
    String caseManagementReference) {}
