package com.onboarding.account.mapper;

import com.onboarding.account.dto.work.WorkClaim;
import com.onboarding.account.dto.work.WorkItemResponse;
import com.onboarding.account.model.WorkItem;

public final class WorkItemMapper {

  private WorkItemMapper() {}

  public static WorkItemResponse toResponse(WorkItem w) {
    return new WorkItemResponse(w.getId(), w.getWorkType().name(), w.getWorkStatus().name(), w.getApplicationId(),
        w.getReferralCaseId(), w.getApplicationEventId(), w.getAttemptCount(), w.getMaxAttempts(),
        w.getNextAttemptAt(), w.getLastErrorCode(), w.getCorrelationId());
  }

  public static WorkClaim toClaim(WorkItem w) {
    return new WorkClaim(w.getId(), w.getWorkType(), w.getApplicationId(), w.getReferralCaseId(),
        w.getApplicationEventId(), w.getAttemptCount(), w.getMaxAttempts(), w.getPayloadReference(),
        w.getCorrelationId());
  }
}
