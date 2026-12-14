package com.onboarding.account.adapter;

import com.onboarding.account.model.MatchOutcome;
import com.onboarding.account.model.ScreeningType;
import java.util.EnumMap;
import java.util.Map;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/** Deterministic stand-in chosen by applicant email prefix: {@code pep.}, {@code highrisk.}, {@code unavail.}. */
@Component
@ConditionalOnProperty(name = "app.adapters.mode", havingValue = "sandbox", matchIfMissing = true)
public class SandboxScreeningAdapter implements ScreeningPort {

  public static final int LOW_SCORE = 10;
  public static final int PEP_SCORE = 45;
  public static final int HIGH_SCORE = 85;

  @Override
  public ScreeningOutcome screen(ScreeningRequest request) {
    String local = SandboxIdentityProviderAdapter.localPart(request.applicantEmail());
    Map<ScreeningType, MatchOutcome> outcomes = new EnumMap<>(ScreeningType.class);
    int score = LOW_SCORE;
    for (ScreeningType type : ScreeningType.values()) {
      outcomes.put(type, MatchOutcome.CLEAR);
    }
    if (local.startsWith("unavail.")) {
      for (ScreeningType type : ScreeningType.values()) {
        outcomes.put(type, MatchOutcome.UNAVAILABLE);
      }
      score = 0;
    } else if (local.startsWith("pep.")) {
      outcomes.put(ScreeningType.PEP, MatchOutcome.MATCH);
      score = PEP_SCORE;
    } else if (local.startsWith("highrisk.")) {
      score = HIGH_SCORE;
    }
    return new ScreeningOutcome(outcomes, score, "SBX-SCR-" + request.runReference());
  }
}
