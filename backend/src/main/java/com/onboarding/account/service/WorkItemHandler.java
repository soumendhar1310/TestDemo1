package com.onboarding.account.service;

import com.onboarding.account.dto.work.WorkClaim;
import com.onboarding.account.model.WorkType;

/** Performs one kind of background work. Throw any runtime exception to request a retry. */
public interface WorkItemHandler {

  WorkType workType();

  void handle(WorkClaim claim);
}
