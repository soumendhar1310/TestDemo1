package com.onboarding.account.adapter;

import com.onboarding.account.model.ProductType;
import java.util.List;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * Deterministic stand-in for the rules engine (no vendor is selected). Answering that the applicant is not a UK
 * resident aged 18 or over records an ineligible assessment; it never declines, and a support need is never an input.
 */
@Component
@ConditionalOnProperty(name = "app.adapters.mode", havingValue = "sandbox", matchIfMissing = true)
public class SandboxRulesEngineAdapter implements RulesEnginePort {

  public static final String Q_UK_RESIDENT = "UK_RESIDENT_18_PLUS";
  public static final String Q_EXISTING_CUSTOMER = "EXISTING_CUSTOMER";
  public static final String REASON_NOT_UK_RESIDENT = "NOT_UK_RESIDENT_18_PLUS";
  public static final String REASON_ELIGIBLE = "ELIGIBLE";
  public static final String DECLARATION_VERSION = "1.0";

  @Override
  public Requirements requirements(ProductType productType, String rulesetVersionLabel) {
    List<String> yesNo = List.of("true", "false");
    return new Requirements(
        List.of(
            new Question(Q_UK_RESIDENT, "Are you 18 or over and living in the UK?", "BOOLEAN", yesNo, true),
            new Question(Q_EXISTING_CUSTOMER, "Do you already hold an account with us?", "BOOLEAN", yesNo, true)),
        List.of(
            new DeclarationText("OWN_BEHALF", DECLARATION_VERSION,
                "I am opening this account for myself, and not on behalf of anyone else."),
            new DeclarationText("UK_TAX_RESIDENT", DECLARATION_VERSION,
                "I am resident in the UK for tax purposes only."),
            new DeclarationText("INFORMATION_ACCURATE", DECLARATION_VERSION,
                "The information I have given is accurate and complete.")),
        List.of("SALARY", "SAVINGS", "PENSION", "GIFT_OR_INHERITANCE"));
  }

  @Override
  public AssessmentResult assess(AssessmentRequest request) {
    boolean ukResident = "true".equalsIgnoreCase(request.answers().get(Q_UK_RESIDENT));
    String evidence = "sandbox-rules/" + request.rulesetVersionLabel();
    if (!ukResident) {
      return new AssessmentResult(false, false, REASON_NOT_UK_RESIDENT, evidence);
    }
    return new AssessmentResult(true, true, REASON_ELIGIBLE, evidence);
  }
}
