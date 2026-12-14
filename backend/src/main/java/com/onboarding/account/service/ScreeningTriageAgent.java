package com.onboarding.account.service;

import com.onboarding.account.model.AgentType;
import com.onboarding.account.model.RiskAssessment;
import com.onboarding.account.model.ScreeningResult;
import com.onboarding.account.repository.RiskAssessmentRepository;
import com.onboarding.account.repository.ScreeningResultRepository;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Summarises screening results and the risk rating for an analyst. Advisory text only. */
@Component
public class ScreeningTriageAgent implements AdvisoryAgent {

  private final ScreeningResultRepository results;
  private final RiskAssessmentRepository risks;

  public ScreeningTriageAgent(ScreeningResultRepository results, RiskAssessmentRepository risks) {
    this.results = results;
    this.risks = risks;
  }

  @Override
  public AgentType type() {
    return AgentType.SCREENING_TRIAGE;
  }

  @Override
  @Transactional(readOnly = true)
  public Output run(Context context) {
    Optional<ScreeningResult> latest =
        results.findFirstByApplicationIdOrderByScreenedAtDescIdDesc(context.applicationId());
    if (latest.isEmpty()) {
      return new Output("No screening results are recorded yet. This is advisory only.", "screening_result:none",
          "application:" + context.applicationId());
    }
    List<ScreeningResult> rows = results.findByApplicationIdAndRunReference(context.applicationId(),
        latest.get().getRunReference()).stream().sorted(Comparator.comparing(ScreeningResult::getScreeningType)).toList();
    String lines = rows.stream().map(r -> r.getScreeningType() + " " + r.getMatchOutcome())
        .collect(Collectors.joining(", "));
    String risk = risks.findByApplicationIdAndCurrentMarker(context.applicationId(), RiskAssessment.CURRENT)
        .map(r -> "Risk rating " + r.getRiskRating() + (r.isRequiresEdd() ? ", enhanced checks suggested" : ""))
        .orElse("No risk rating recorded");
    return new Output("Screening: " + lines + ". " + risk + ". Review the evidence before deciding; this is advisory only.",
        "screening_result:" + latest.get().getRunReference(), "application:" + context.applicationId());
  }
}
