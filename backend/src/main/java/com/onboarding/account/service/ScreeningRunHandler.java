package com.onboarding.account.service;

import com.onboarding.account.adapter.ScreeningPort;
import com.onboarding.account.dto.work.WorkClaim;
import com.onboarding.account.exception.DependencyUnavailableException;
import com.onboarding.account.model.MatchOutcome;
import com.onboarding.account.model.ScreeningType;
import com.onboarding.account.model.WorkType;
import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;
import org.springframework.stereotype.Component;

/**
 * Runs screening for an application in SCREENING. The run reference comes from the work item, so a retry or a
 * repeat updates the same rows. Any UNAVAILABLE result is recorded, never treated as a pass, and the item retries.
 */
@Component
public class ScreeningRunHandler implements WorkItemHandler {

  private final ScreeningService screening;
  private final ScreeningPort port;

  public ScreeningRunHandler(ScreeningService screening, ScreeningPort port) {
    this.screening = screening;
    this.port = port;
  }

  @Override
  public WorkType workType() {
    return WorkType.SCREENING_RUN;
  }

  @Override
  public void handle(WorkClaim claim) {
    String runReference = "run-" + claim.id();
    Optional<ScreeningPort.ScreeningRequest> request = screening.prepare(claim.applicationId(), runReference);
    if (request.isEmpty()) {
      return;
    }
    ScreeningPort.ScreeningOutcome outcome;
    try {
      outcome = port.screen(request.get());
    } catch (RuntimeException e) {
      outcome = allUnavailable();
    }
    boolean conclusive = screening.saveResults(claim.applicationId(), runReference, outcome);
    if (!conclusive) {
      throw new DependencyUnavailableException("Screening is unavailable; it will be retried");
    }
    screening.conclude(claim.applicationId(), runReference, outcome);
  }

  private static ScreeningPort.ScreeningOutcome allUnavailable() {
    Map<ScreeningType, MatchOutcome> outcomes = new EnumMap<>(ScreeningType.class);
    for (ScreeningType type : ScreeningType.values()) {
      outcomes.put(type, MatchOutcome.UNAVAILABLE);
    }
    return new ScreeningPort.ScreeningOutcome(outcomes, 0, null);
  }
}
