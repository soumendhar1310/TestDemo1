package com.onboarding.account.adapter;

import com.onboarding.account.model.ProductType;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** The versioned eligibility rules engine. Rule content and thresholds stay inside the engine. */
public interface RulesEnginePort {

  record Question(String questionCode, String prompt, String answerType, List<String> choices, boolean required) {}

  record DeclarationText(String declarationType, String declarationVersion, String text) {}

  record Requirements(List<Question> questions, List<DeclarationText> declarations,
      List<String> sourceOfFundsCategories) {}

  /** Answers are keyed by question code. No personal data is passed to the engine. */
  record AssessmentRequest(UUID applicationId, ProductType productType, String rulesetVersionLabel,
      Map<String, String> answers) {}

  record AssessmentResult(boolean eligible, boolean basicAccountEligible, String outcomeReasonCode,
      String evidenceReference) {}

  Requirements requirements(ProductType productType, String rulesetVersionLabel);

  AssessmentResult assess(AssessmentRequest request);
}
