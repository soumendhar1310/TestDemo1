package com.onboarding.account.service;

import com.onboarding.account.dto.account.GateResultResponse;
import com.onboarding.account.model.ConfirmationOfPayeeResult;
import com.onboarding.account.model.ConsentRecord;
import com.onboarding.account.model.CopResultStatus;
import com.onboarding.account.model.DecisionOutcome;
import com.onboarding.account.model.GateCode;
import com.onboarding.account.model.IdentityResult;
import com.onboarding.account.model.IdentityVerification;
import com.onboarding.account.model.MatchOutcome;
import com.onboarding.account.model.OnboardingDecision;
import com.onboarding.account.model.ProductTermsDisclosure;
import com.onboarding.account.model.ProductTermsVersion;
import com.onboarding.account.model.ReferralCase;
import com.onboarding.account.model.ScreeningResult;
import com.onboarding.account.model.ScreeningResultStatus;
import com.onboarding.account.model.ScreeningType;
import com.onboarding.account.model.Application;
import com.onboarding.account.model.AcceptanceOutcome;
import com.onboarding.account.model.DecisionSource;
import com.onboarding.account.model.PayeeLink;
import com.onboarding.account.exception.NotFoundException;
import com.onboarding.account.repository.ApplicationRepository;
import com.onboarding.account.repository.ConfirmationOfPayeeResultRepository;
import com.onboarding.account.repository.ConsentDisclosureEvidenceRepository;
import com.onboarding.account.repository.ConsentRecordRepository;
import com.onboarding.account.repository.IdentityVerificationRepository;
import com.onboarding.account.repository.OnboardingDecisionRepository;
import com.onboarding.account.repository.PayeeLinkRepository;
import com.onboarding.account.repository.ProductTermsDisclosureRepository;
import com.onboarding.account.repository.ProductTermsVersionRepository;
import com.onboarding.account.repository.ReferralCaseRepository;
import com.onboarding.account.repository.ScreeningResultRepository;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Evaluates the opening gates in the order of policy {@code opening.required_gates}. The same evaluation serves
 * readiness and opening. A record that is missing is never a pass.
 */
@Component
public class GateEvaluator {

  private final PolicyService policies;
  private final ApplicationRepository applications;
  private final IdentityVerificationRepository verifications;
  private final ScreeningResultRepository screening;
  private final ReferralCaseRepository cases;
  private final OnboardingDecisionRepository decisions;
  private final ConsentRecordRepository consents;
  private final ConsentDisclosureEvidenceRepository evidence;
  private final ProductTermsVersionRepository terms;
  private final ProductTermsDisclosureRepository termsDisclosures;
  private final PayeeLinkRepository links;
  private final ConfirmationOfPayeeResultRepository copResults;

  public GateEvaluator(PolicyService policies, ApplicationRepository applications,
      IdentityVerificationRepository verifications, ScreeningResultRepository screening,
      ReferralCaseRepository cases, OnboardingDecisionRepository decisions, ConsentRecordRepository consents,
      ConsentDisclosureEvidenceRepository evidence, ProductTermsVersionRepository terms,
      ProductTermsDisclosureRepository termsDisclosures, PayeeLinkRepository links,
      ConfirmationOfPayeeResultRepository copResults) {
    this.policies = policies;
    this.applications = applications;
    this.verifications = verifications;
    this.screening = screening;
    this.cases = cases;
    this.decisions = decisions;
    this.consents = consents;
    this.evidence = evidence;
    this.terms = terms;
    this.termsDisclosures = termsDisclosures;
    this.links = links;
    this.copResults = copResults;
  }

  /** Every required gate, in policy order. */
  @Transactional(readOnly = true)
  public List<GateResultResponse> evaluate(UUID applicationId) {
    Application application = applications.findById(applicationId)
        .orElseThrow(() -> new NotFoundException("Application not found"));
    List<GateResultResponse> results = new ArrayList<>();
    for (GateCode gate : required()) {
      results.add(evaluate(gate, application));
    }
    return results;
  }

  /** One gate, for callers that need only identity and sanctions. */
  @Transactional(readOnly = true)
  public GateResultResponse evaluate(GateCode gate, UUID applicationId) {
    return evaluate(gate, applications.findById(applicationId)
        .orElseThrow(() -> new NotFoundException("Application not found")));
  }

  List<GateCode> required() {
    return Arrays.stream(policies.getText(PolicyService.OPENING_REQUIRED_GATES).split(","))
        .map(String::trim).filter(s -> !s.isEmpty()).map(GateCode::valueOf).toList();
  }

  private GateResultResponse evaluate(GateCode gate, Application application) {
    UUID id = application.getId();
    return switch (gate) {
      case IDENTITY_PASSED -> identity(id);
      case SANCTIONS_PASSED -> sanctions(id);
      case REFERRAL_RESOLVED -> referral(id);
      case CURRENT_TERMS_ACCEPTED -> termsAccepted(application);
      case ALL_DISCLOSURES_EVIDENCED -> disclosures(application);
      case COP_RECORDED_WHERE_LINKED -> cop(id);
    };
  }

  private static GateResultResponse result(GateCode gate, boolean passed, String reason) {
    return new GateResultResponse(gate, passed, passed ? null : reason);
  }

  private GateResultResponse identity(UUID id) {
    Optional<IdentityVerification> v = verifications.findByApplicationIdAndCurrentMarker(id,
        IdentityVerification.CURRENT);
    boolean ok = v.isPresent() && v.get().getVerificationResult() == IdentityResult.PASSED
        && v.get().getVerifiedAt() != null;
    return result(GateCode.IDENTITY_PASSED, ok, "Your identity has not been verified yet.");
  }

  private GateResultResponse sanctions(UUID id) {
    Optional<ScreeningResult> latest = screening.findFirstByApplicationIdOrderByScreenedAtDescIdDesc(id);
    boolean ok = latest.isPresent() && screening.findByApplicationIdAndRunReference(id, latest.get().getRunReference())
        .stream().anyMatch(r -> r.getScreeningType() == ScreeningType.SANCTIONS
            && r.getResultStatus() == ScreeningResultStatus.COMPLETED && r.getMatchOutcome() == MatchOutcome.CLEAR);
    return result(GateCode.SANCTIONS_PASSED, ok, "Our checks are not complete.");
  }

  private GateResultResponse referral(UUID id) {
    List<ReferralCase> open = cases.findByApplicationIdAndOpenMarker(id, ReferralCase.OPEN);
    boolean ok = open.isEmpty();
    if (!ok) {
      Optional<OnboardingDecision> current = decisions.findByApplicationIdAndCurrentMarker(id,
          OnboardingDecision.CURRENT);
      ok = current.isPresent() && current.get().getDecisionSource() == DecisionSource.ANALYST
          && current.get().getOutcome() == DecisionOutcome.APPROVED;
    }
    return result(GateCode.REFERRAL_RESOLVED, ok, "A review of your application is still open.");
  }

  private Optional<ProductTermsVersion> currentTerms(Application application) {
    return terms.findByProductIdAndCurrentMarker(application.getProductId(), "CURRENT");
  }

  private Optional<ConsentRecord> consent(Application application) {
    return consents.findByApplicationIdAndCurrentMarker(application.getId(), ConsentRecord.CURRENT);
  }

  private GateResultResponse termsAccepted(Application application) {
    Optional<ProductTermsVersion> current = currentTerms(application);
    Optional<ConsentRecord> consent = consent(application);
    boolean ok = current.isPresent() && consent.isPresent() && consent.get().isTermsAccepted()
        && consent.get().getTermsVersionId().equals(current.get().getId());
    return result(GateCode.CURRENT_TERMS_ACCEPTED, ok, "The current terms have not been accepted.");
  }

  private GateResultResponse disclosures(Application application) {
    Optional<ProductTermsVersion> current = currentTerms(application);
    Optional<ConsentRecord> consent = consent(application);
    boolean ok = false;
    if (current.isPresent() && consent.isPresent()) {
      Set<UUID> accepted = evidence.findByConsentIdOrderByPresentedAtAsc(consent.get().getId()).stream()
          .filter(e -> e.getAcceptanceOutcome() == AcceptanceOutcome.ACCEPTED)
          .map(e -> e.getDisclosureVersionId()).collect(Collectors.toSet());
      Set<UUID> required = termsDisclosures.findByTermsVersionIdOrderByDisplayOrderAsc(current.get().getId()).stream()
          .filter(ProductTermsDisclosure::isRequired).map(ProductTermsDisclosure::getDisclosureVersionId)
          .collect(Collectors.toSet());
      ok = !required.isEmpty() && accepted.containsAll(required);
    }
    return result(GateCode.ALL_DISCLOSURES_EVIDENCED, ok, "Not every required disclosure has been accepted.");
  }

  private GateResultResponse cop(UUID id) {
    boolean ok = true;
    for (PayeeLink link : links.findByApplicationId(id)) {
      Optional<ConfirmationOfPayeeResult> result = copResults.findById(link.getCopResultId());
      ok &= result.isPresent() && result.get().getResultStatus() == CopResultStatus.RECORDED;
    }
    return result(GateCode.COP_RECORDED_WHERE_LINKED, ok, "The payee check has no recorded result.");
  }
}
