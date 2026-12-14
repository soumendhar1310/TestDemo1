package com.onboarding.account.unit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.onboarding.account.dto.account.GateResultResponse;
import com.onboarding.account.model.AcceptanceOutcome;
import com.onboarding.account.model.Application;
import com.onboarding.account.model.ConfirmationOfPayeeResult;
import com.onboarding.account.model.ConsentDisclosureEvidence;
import com.onboarding.account.model.ConsentRecord;
import com.onboarding.account.model.CopMatch;
import com.onboarding.account.model.CopResultStatus;
import com.onboarding.account.model.GateCode;
import com.onboarding.account.model.IdentityMethod;
import com.onboarding.account.model.IdentityResult;
import com.onboarding.account.model.IdentityVerification;
import com.onboarding.account.model.MatchOutcome;
import com.onboarding.account.model.PayeeLink;
import com.onboarding.account.model.ProductTermsDisclosure;
import com.onboarding.account.model.ProductTermsVersion;
import com.onboarding.account.model.ReferralCase;
import com.onboarding.account.model.ReferralTrigger;
import com.onboarding.account.model.ScreeningResult;
import com.onboarding.account.model.ScreeningType;
import com.onboarding.account.model.ConsentChannel;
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
import com.onboarding.account.service.GateEvaluator;
import com.onboarding.account.service.PolicyService;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Each gate has one test where only that gate fails; a missing record is never a pass. */
class GateEvaluatorTest {

  private static final Instant NOW = Instant.parse("2026-01-10T09:00:00Z");
  private final UUID productId = UUID.randomUUID();
  private final Application application = Application.start(UUID.randomUUID(), "APP-1", UUID.randomUUID(), productId, NOW, "t");
  private final UUID appId = application.getId();

  private IdentityVerificationRepository verifications;
  private ScreeningResultRepository screening;
  private ReferralCaseRepository cases;
  private OnboardingDecisionRepository decisions;
  private ConsentRecordRepository consents;
  private ConsentDisclosureEvidenceRepository evidence;
  private ProductTermsVersionRepository terms;
  private ProductTermsDisclosureRepository termsDisclosures;
  private PayeeLinkRepository links;
  private ConfirmationOfPayeeResultRepository cop;
  private GateEvaluator evaluator;

  private ProductTermsVersion current;
  private ConsentRecord consent;
  private final UUID disclosureId = UUID.randomUUID();

  @BeforeEach
  void setUp() {
    PolicyService policies = mock(PolicyService.class);
    when(policies.getText(PolicyService.OPENING_REQUIRED_GATES)).thenReturn("IDENTITY_PASSED,SANCTIONS_PASSED,"
        + "REFERRAL_RESOLVED,CURRENT_TERMS_ACCEPTED,ALL_DISCLOSURES_EVIDENCED,COP_RECORDED_WHERE_LINKED");
    ApplicationRepository applications = mock(ApplicationRepository.class);
    when(applications.findById(appId)).thenReturn(Optional.of(application));
    verifications = mock(IdentityVerificationRepository.class);
    screening = mock(ScreeningResultRepository.class);
    cases = mock(ReferralCaseRepository.class);
    decisions = mock(OnboardingDecisionRepository.class);
    consents = mock(ConsentRecordRepository.class);
    evidence = mock(ConsentDisclosureEvidenceRepository.class);
    terms = mock(ProductTermsVersionRepository.class);
    termsDisclosures = mock(ProductTermsDisclosureRepository.class);
    links = mock(PayeeLinkRepository.class);
    cop = mock(ConfirmationOfPayeeResultRepository.class);
    evaluator = new GateEvaluator(policies, applications, verifications, screening, cases, decisions, consents,
        evidence, terms, termsDisclosures, links, cop);
    passEverything();
  }

  private void passEverything() {
    IdentityVerification v = new IdentityVerification(UUID.randomUUID(), appId, IdentityResult.PENDING, null,
        IdentityMethod.DIGITAL, "c");
    v.record(IdentityResult.PASSED, NOW, "p", "e", null);
    when(verifications.findByApplicationIdAndCurrentMarker(appId, IdentityVerification.CURRENT)).thenReturn(Optional.of(v));
    ScreeningResult sanctions = new ScreeningResult(UUID.randomUUID(), appId, ScreeningType.SANCTIONS,
        MatchOutcome.CLEAR, "p", NOW, "run-1", "c");
    when(screening.findFirstByApplicationIdOrderByScreenedAtDescIdDesc(appId)).thenReturn(Optional.of(sanctions));
    when(screening.findByApplicationIdAndRunReference(appId, "run-1")).thenReturn(List.of(sanctions));
    when(cases.findByApplicationIdAndOpenMarker(appId, ReferralCase.OPEN)).thenReturn(List.of());
    current = new ProductTermsVersion(UUID.randomUUID(), productId, "v3.2", LocalDate.of(2025, 11, 1), "ref");
    when(terms.findByProductIdAndCurrentMarker(productId, "CURRENT")).thenReturn(Optional.of(current));
    consent = new ConsentRecord(UUID.randomUUID(), appId, current.getId(), NOW, true, false, ConsentChannel.WEB, "h", "c");
    when(consents.findByApplicationIdAndCurrentMarker(appId, ConsentRecord.CURRENT)).thenReturn(Optional.of(consent));
    when(termsDisclosures.findByTermsVersionIdOrderByDisplayOrderAsc(current.getId()))
        .thenReturn(List.of(new ProductTermsDisclosure(UUID.randomUUID(), current.getId(), disclosureId, 1, true)));
    when(evidence.findByConsentIdOrderByPresentedAtAsc(consent.getId())).thenReturn(List.of(
        new ConsentDisclosureEvidence(UUID.randomUUID(), consent.getId(), disclosureId, NOW, NOW,
            AcceptanceOutcome.ACCEPTED, "r")));
    when(links.findByApplicationId(appId)).thenReturn(List.of());
  }

  private List<GateCode> failing() {
    return evaluator.evaluate(appId).stream().filter(g -> !g.passed()).map(GateResultResponse::gate).toList();
  }

  @Test
  void everythingInPlacePassesAllSixInPolicyOrder() {
    List<GateResultResponse> all = evaluator.evaluate(appId);
    assertThat(all).extracting(GateResultResponse::gate).containsExactly(GateCode.values());
    assertThat(failing()).isEmpty();
  }

  @Test
  void identityNotPassedFailsOnlyIdentity() {
    IdentityVerification failed = new IdentityVerification(UUID.randomUUID(), appId, IdentityResult.PENDING, null,
        IdentityMethod.DIGITAL, "c");
    when(verifications.findByApplicationIdAndCurrentMarker(appId, IdentityVerification.CURRENT)).thenReturn(Optional.of(failed));
    assertThat(failing()).containsExactly(GateCode.IDENTITY_PASSED);
  }

  @Test
  void missingIdentityRecordIsNeverAPass() {
    when(verifications.findByApplicationIdAndCurrentMarker(appId, IdentityVerification.CURRENT)).thenReturn(Optional.empty());
    assertThat(failing()).containsExactly(GateCode.IDENTITY_PASSED);
  }

  @Test
  void sanctionsNotClearFailsOnlySanctions() {
    ScreeningResult hit = new ScreeningResult(UUID.randomUUID(), appId, ScreeningType.SANCTIONS,
        MatchOutcome.POTENTIAL_MATCH, "p", NOW, "run-1", "c");
    when(screening.findByApplicationIdAndRunReference(appId, "run-1")).thenReturn(List.of(hit));
    assertThat(failing()).containsExactly(GateCode.SANCTIONS_PASSED);
  }

  @Test
  void noScreeningAtAllFailsSanctions() {
    when(screening.findFirstByApplicationIdOrderByScreenedAtDescIdDesc(appId)).thenReturn(Optional.empty());
    assertThat(failing()).containsExactly(GateCode.SANCTIONS_PASSED);
  }

  @Test
  void anOpenCaseWithoutAnAnalystApprovalFailsOnlyReferral() {
    when(cases.findByApplicationIdAndOpenMarker(appId, ReferralCase.OPEN)).thenReturn(List.of(
        new ReferralCase(UUID.randomUUID(), "RC-1", appId, ReferralTrigger.PEP, NOW, "c", "t")));
    when(decisions.findByApplicationIdAndCurrentMarker(any(), any())).thenReturn(Optional.empty());
    assertThat(failing()).containsExactly(GateCode.REFERRAL_RESOLVED);
  }

  @Test
  void noConsentFailsTermsAndDisclosures() {
    when(consents.findByApplicationIdAndCurrentMarker(appId, ConsentRecord.CURRENT)).thenReturn(Optional.empty());
    assertThat(failing()).containsExactly(GateCode.CURRENT_TERMS_ACCEPTED, GateCode.ALL_DISCLOSURES_EVIDENCED);
  }

  @Test
  void aConsentToAnOlderTermsVersionFailsTheTermsGate() {
    ConsentRecord old = new ConsentRecord(UUID.randomUUID(), appId, UUID.randomUUID(), NOW, true, false,
        ConsentChannel.WEB, "h", "c");
    when(consents.findByApplicationIdAndCurrentMarker(appId, ConsentRecord.CURRENT)).thenReturn(Optional.of(old));
    when(evidence.findByConsentIdOrderByPresentedAtAsc(old.getId())).thenReturn(List.of(
        new ConsentDisclosureEvidence(UUID.randomUUID(), old.getId(), disclosureId, NOW, NOW,
            AcceptanceOutcome.ACCEPTED, "r")));
    assertThat(failing()).containsExactly(GateCode.CURRENT_TERMS_ACCEPTED);
  }

  @Test
  void aMissingDisclosureEvidenceRowFailsOnlyTheDisclosureGate() {
    when(evidence.findByConsentIdOrderByPresentedAtAsc(consent.getId())).thenReturn(List.of());
    assertThat(failing()).containsExactly(GateCode.ALL_DISCLOSURES_EVIDENCED);
  }

  @Test
  void aLinkWithoutARecordedResultFailsOnlyTheCopGate() {
    UUID resultId = UUID.randomUUID();
    when(links.findByApplicationId(appId)).thenReturn(List.of(
        new PayeeLink(UUID.randomUUID(), appId, UUID.randomUUID(), resultId, NOW)));
    when(cop.findById(resultId)).thenReturn(Optional.of(new ConfirmationOfPayeeResult(resultId, UUID.randomUUID(),
        CopResultStatus.UNAVAILABLE, CopMatch.NOT_CHECKED, NOW, null, "c")));
    assertThat(failing()).containsExactly(GateCode.COP_RECORDED_WHERE_LINKED);
    when(cop.findById(resultId)).thenReturn(Optional.empty());
    assertThat(failing()).containsExactly(GateCode.COP_RECORDED_WHERE_LINKED);
  }
}
