package com.onboarding.account.dto.decision;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.onboarding.account.dto.application.ApplicationResponse;
import com.onboarding.account.dto.referral.ReferralCaseSummary;

public record DecideReferralResponse(
    DecisionResponse decision, ApplicationResponse application, @JsonProperty("case") ReferralCaseSummary referralCase) {}
