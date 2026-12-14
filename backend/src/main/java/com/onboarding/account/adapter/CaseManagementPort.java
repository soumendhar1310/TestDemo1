package com.onboarding.account.adapter;

import com.onboarding.account.model.ReferralTrigger;
import java.time.Instant;
import java.util.UUID;

/** The case-management capability that mirrors referral cases. No product is selected. */
public interface CaseManagementPort {

  record CaseRequest(String caseReference, UUID applicationId, ReferralTrigger trigger, Instant decisionTargetAt) {}

  /** Creates (or finds, by case reference) the external case and returns its reference. */
  String createCase(CaseRequest request);
}
