package com.onboarding.account.service;

import com.onboarding.account.adapter.CaseManagementPort;
import com.onboarding.account.dto.work.WorkClaim;
import com.onboarding.account.model.WorkType;
import java.util.Optional;
import org.springframework.stereotype.Component;

/** Mirrors a new referral case into case management. A port failure throws, so the item retries. */
@Component
public class CaseSyncHandler implements WorkItemHandler {

  private final ReferralService referrals;
  private final CaseManagementPort port;

  public CaseSyncHandler(ReferralService referrals, CaseManagementPort port) {
    this.referrals = referrals;
    this.port = port;
  }

  @Override
  public WorkType workType() {
    return WorkType.CASE_SYNC;
  }

  @Override
  public void handle(WorkClaim claim) {
    if (claim.referralCaseId() == null) {
      return;
    }
    Optional<CaseManagementPort.CaseRequest> request = referrals.syncRequest(claim.referralCaseId());
    if (request.isEmpty()) {
      return;
    }
    String reference = port.createCase(request.get());
    referrals.linkCaseManagement(claim.referralCaseId(), reference);
  }
}
