package com.onboarding.account.service;

import com.onboarding.account.exception.PolicyNotConfiguredException;
import com.onboarding.account.model.RiskAssessment;
import com.onboarding.account.model.RiskRating;
import com.onboarding.account.repository.RiskAssessmentRepository;
import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Turns the provider's score into a rating using policy {@code risk.rating.thresholds} (for example {@code medium>=40;high>=70}). */
@Service
public class RiskService {

  private final RiskAssessmentRepository risks;
  private final PolicyService policies;
  private final Clock clock;

  public RiskService(RiskAssessmentRepository risks, PolicyService policies, Clock clock) {
    this.risks = risks;
    this.policies = policies;
    this.clock = clock;
  }

  /** One assessment per run reference; the new one becomes current and the previous one is retired. */
  @Transactional
  public RiskAssessment assess(UUID applicationId, String runReference, int score) {
    var existing = risks.findByApplicationIdAndRunReference(applicationId, runReference);
    if (existing.isPresent()) {
      return existing.get();
    }
    RiskRating rating = rate(score);
    risks.findByApplicationIdAndCurrentMarker(applicationId, RiskAssessment.CURRENT).ifPresent(old -> {
      old.retire();
      risks.saveAndFlush(old);
    });
    return risks.saveAndFlush(new RiskAssessment(UUID.randomUUID(), applicationId, rating, score,
        rating == RiskRating.HIGH, runReference, Instant.now(clock).truncatedTo(ChronoUnit.MILLIS),
        "sandbox-risk/" + runReference));
  }

  RiskRating rate(int score) {
    String text = policies.getText(PolicyService.RISK_RATING_THRESHOLDS);
    int medium = Integer.MAX_VALUE;
    int high = Integer.MAX_VALUE;
    try {
      for (String part : text.split(";")) {
        String[] pair = part.trim().split(">=");
        if (pair.length != 2) {
          throw new PolicyNotConfiguredException(PolicyService.RISK_RATING_THRESHOLDS);
        }
        int value = Integer.parseInt(pair[1].trim());
        switch (pair[0].trim().toLowerCase(java.util.Locale.ROOT)) {
          case "medium" -> medium = value;
          case "high" -> high = value;
          default -> throw new PolicyNotConfiguredException(PolicyService.RISK_RATING_THRESHOLDS);
        }
      }
    } catch (NumberFormatException e) {
      throw new PolicyNotConfiguredException(PolicyService.RISK_RATING_THRESHOLDS);
    }
    if (score >= high) {
      return RiskRating.HIGH;
    }
    return score >= medium ? RiskRating.MEDIUM : RiskRating.LOW;
  }
}
