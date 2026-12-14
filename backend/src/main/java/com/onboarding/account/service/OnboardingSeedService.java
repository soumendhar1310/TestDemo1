package com.onboarding.account.service;

import com.onboarding.account.dto.decision.DecideReferralRequest;
import com.onboarding.account.dto.decision.DeclineReasonInput;
import com.onboarding.account.dto.payee.SubmitPayeeRequest;
import com.onboarding.account.dto.terms.AcceptTermsRequest;
import com.onboarding.account.dto.terms.CurrentTermsResponse;
import com.onboarding.account.dto.terms.DisclosureRef;
import com.onboarding.account.model.Application;
import com.onboarding.account.model.ConsentChannel;
import com.onboarding.account.model.DecisionOutcome;
import com.onboarding.account.model.LifecycleState;
import com.onboarding.account.model.OnboardingRole;
import com.onboarding.account.model.ReferralCase;
import com.onboarding.account.repository.ApplicationRepository;
import com.onboarding.account.repository.ReferralCaseRepository;
import com.onboarding.account.security.CurrentUser;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.springframework.stereotype.Service;

/** Development seed steps for the decision and opening personas. Each step checks state first, so a re-run is a no-op. */
@Service
public class OnboardingSeedService {

  static final String DECLINE_ADDRESS =
      "We could not match the address you gave with the records we hold for you.";
  static final String DECLINE_FUNDS =
      "We were not able to confirm the source of the money you plan to pay in.";

  private final ReferralCaseRepository cases;
  private final ApplicationRepository applications;
  private final DecisionService decisions;
  private final TermsService terms;
  private final ConsentService consents;
  private final PayeeService payees;
  private final AccountService accounts;

  public OnboardingSeedService(ReferralCaseRepository cases, ApplicationRepository applications,
      DecisionService decisions, TermsService terms, ConsentService consents, PayeeService payees,
      AccountService accounts) {
    this.cases = cases;
    this.applications = applications;
    this.decisions = decisions;
    this.terms = terms;
    this.consents = consents;
    this.payees = payees;
    this.accounts = accounts;
  }

  /** The analyst declines the case with two plain-language reasons; the basic account is offered. */
  public void declineCase(String caseReference, UUID analystId) {
    ReferralCase c = cases.findByCaseReference(caseReference).orElse(null);
    if (c == null || !c.isOpen()) {
      return;
    }
    CurrentUser analyst = new CurrentUser(analystId, UUID.randomUUID(), "seed", "ANALYST", analystId,
        Set.of(OnboardingRole.ONBOARDING_ANALYST));
    decisions.decide(c.getId(), new DecideReferralRequest(DecisionOutcome.DECLINED, c.getVersion(),
        List.of(new DeclineReasonInput(DECLINE_ADDRESS, "ADDRESS_NOT_MATCHED"),
            new DeclineReasonInput(DECLINE_FUNDS, "SOURCE_OF_FUNDS_NOT_CONFIRMED")), null, "Seeded decline"),
        analyst, "seed-decline-" + caseReference);
  }

  /** Consent to the current terms, a matching linked payee, and the opened account 00-00-00 / 12345678. */
  public void openAccount(UUID applicationId, UUID applicantId, String email) {
    Application application = applications.findById(applicationId).orElseThrow();
    if (application.getLifecycleState() != LifecycleState.APPROVED) {
      return;
    }
    CurrentUser user = new CurrentUser(applicantId, UUID.randomUUID(), email, "APPLICANT", applicantId,
        Set.of("APPLICANT"));
    CurrentTermsResponse current = terms.currentTerms(application.getProductId(), user);
    consents.acceptTerms(applicationId, user, "seed-consent-" + applicationId, new AcceptTermsRequest(
        current.termsVersionId(), true, current.disclosures().stream().map(DisclosureRef::disclosureVersionId).toList(),
        false, ConsentChannel.WEB));
    payees.submitPayee(applicationId, user, "seed-payee-" + applicationId,
        new SubmitPayeeRequest("Kira Tan", "20012345678"));
    accounts.recordOpened(applicationId, "seed-open-" + applicationId, "SBX-ACC-12345678", "00-00-00", "12345678");
  }
}
