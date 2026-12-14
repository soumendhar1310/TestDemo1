package com.onboarding.account.adapter;

import com.onboarding.account.model.MatchOutcome;
import com.onboarding.account.model.ScreeningType;
import java.util.Map;
import java.util.UUID;

/** The sanctions, PEP and adverse-media screening service. Backend only; no vendor is selected. */
public interface ScreeningPort {

  record ScreeningRequest(UUID applicationId, String applicantEmail, String runReference) {}

  /** One outcome per type plus the provider's risk score. */
  record ScreeningOutcome(Map<ScreeningType, MatchOutcome> outcomes, int riskScore, String providerReference) {}

  /** Throws any runtime exception when the service cannot answer; that is never treated as a pass. */
  ScreeningOutcome screen(ScreeningRequest request);
}
