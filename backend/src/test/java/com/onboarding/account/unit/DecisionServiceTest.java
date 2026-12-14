package com.onboarding.account.unit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.onboarding.account.dto.decision.DecideReferralRequest;
import com.onboarding.account.dto.decision.DeclineReasonInput;
import com.onboarding.account.exception.ApiException;
import com.onboarding.account.exception.ForbiddenException;
import com.onboarding.account.exception.ValidationException;
import com.onboarding.account.model.Application;
import com.onboarding.account.model.DecisionOutcome;
import com.onboarding.account.model.EligibilityAssessment;
import com.onboarding.account.model.LifecycleState;
import com.onboarding.account.model.OnboardingDecision;
import com.onboarding.account.model.Product;
import com.onboarding.account.model.ProductType;
import com.onboarding.account.model.ReferralCase;
import com.onboarding.account.model.ReferralTrigger;
import com.onboarding.account.repository.ApplicationRepository;
import com.onboarding.account.repository.BasicAccountOfferRepository;
import com.onboarding.account.repository.CustomerNotificationRepository;
import com.onboarding.account.repository.DeclineReasonRepository;
import com.onboarding.account.repository.EligibilityAssessmentRepository;
import com.onboarding.account.repository.OnboardingDecisionRepository;
import com.onboarding.account.repository.ProductRepository;
import com.onboarding.account.repository.ReferralCaseRepository;
import com.onboarding.account.security.CurrentUser;
import com.onboarding.account.service.ApplicationAccess;
import com.onboarding.account.service.ApplicationEventService;
import com.onboarding.account.service.AuditService;
import com.onboarding.account.service.DecisionService;
import com.onboarding.account.service.DecisionViewAssembler;
import com.onboarding.account.service.IdempotencyService;
import com.onboarding.account.service.LifecycleGateService;
import com.onboarding.account.service.LifecycleStateMachine;
import com.onboarding.account.service.PolicyService;
import com.onboarding.account.service.ReferralService;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class DecisionServiceTest {

  private static final Instant NOW = Instant.parse("2026-01-10T09:00:00Z");
  private final UUID analystId = UUID.randomUUID();
  private final CurrentUser analyst = new CurrentUser(analystId, UUID.randomUUID(), "a@demo.local", "ANALYST", analystId,
      Set.of("ONBOARDING_ANALYST"));

  private ReferralService referrals;
  private ReferralCaseRepository cases;
  private ApplicationRepository applications;
  private OnboardingDecisionRepository decisions;
  private EligibilityAssessmentRepository eligibility;
  private ProductRepository products;
  private BasicAccountOfferRepository offers;
  private LifecycleGateService gates;
  private ApplicationEventService events;
  private PolicyService policies;
  private DecisionService service;
  private ReferralCase referral;
  private Application application;
  private UUID productId;

  @BeforeEach
  void setUp() {
    productId = UUID.randomUUID();
    application = Application.start(UUID.randomUUID(), "APP-1", UUID.randomUUID(), productId, NOW, "t");
    application.applyState(LifecycleState.MANUAL_REVIEW, NOW, "test");
    referral = new ReferralCase(UUID.randomUUID(), "RC-1", application.getId(), ReferralTrigger.PEP, NOW, "c", "t");
    referrals = mock(ReferralService.class);
    cases = mock(ReferralCaseRepository.class);
    applications = mock(ApplicationRepository.class);
    decisions = mock(OnboardingDecisionRepository.class);
    eligibility = mock(EligibilityAssessmentRepository.class);
    products = mock(ProductRepository.class);
    offers = mock(BasicAccountOfferRepository.class);
    gates = mock(LifecycleGateService.class);
    events = mock(ApplicationEventService.class);
    policies = mock(PolicyService.class);
    when(referrals.load(referral.getId())).thenReturn(referral);
    when(applications.findById(application.getId())).thenReturn(Optional.of(application));
    when(decisions.saveAndFlush(any(OnboardingDecision.class))).thenAnswer(i -> i.getArgument(0));
    when(policies.getBoolean(PolicyService.BASIC_ACCOUNT_OFFER)).thenReturn(true);
    ApplicationAccess access = mock(ApplicationAccess.class);
    when(access.analyst(any())).thenAnswer(i -> {
      CurrentUser u = i.getArgument(0);
      if (!u.isAnalyst()) {
        throw new ForbiddenException("no");
      }
      return u.principalId();
    });
    service = new DecisionService(access, referrals, cases, applications, decisions, mock(DeclineReasonRepository.class),
        offers, eligibility, products, mock(CustomerNotificationRepository.class),
        new LifecycleStateMachine(Clock.fixed(NOW, ZoneOffset.UTC)), gates, events, mock(IdempotencyService.class),
        policies, mock(DecisionViewAssembler.class), mock(AuditService.class), Clock.fixed(NOW, ZoneOffset.UTC));
  }

  private DecideReferralRequest request(DecisionOutcome outcome, String... reasons) {
    return new DecideReferralRequest(outcome, 0L,
        java.util.Arrays.stream(reasons).map(r -> new DeclineReasonInput(r, null)).toList(), null, null);
  }

  private void eligibleStandardProduct(boolean basicEligible) {
    Product product = new Product(productId, "EVERYDAY_CURRENT", ProductType.CURRENT, "Everyday", null, null, null,
        null, true, null);
    when(products.findById(productId)).thenReturn(Optional.of(product));
    Product basic = new Product(UUID.randomUUID(), "BASIC_BANK_ACCOUNT", ProductType.BASIC_BANK, "Basic", null, null,
        null, null, true, null);
    when(products.findByActiveTrueAndProductType(ProductType.BASIC_BANK)).thenReturn(List.of(basic));
    EligibilityAssessment e = new EligibilityAssessment(UUID.randomUUID(), application.getId(), UUID.randomUUID(), true,
        basicEligible, NOW, "ELIGIBLE", null, null);
    when(eligibility.findByApplicationIdAndCurrentMarker(application.getId(), EligibilityAssessment.CURRENT))
        .thenReturn(Optional.of(e));
  }

  @Test
  void anApplicantCannotDecide() {
    CurrentUser applicant = new CurrentUser(UUID.randomUUID(), UUID.randomUUID(), "x", "APPLICANT", UUID.randomUUID(),
        Set.of("APPLICANT"));
    assertThatThrownBy(() -> service.decide(referral.getId(), request(DecisionOutcome.REFERRED), applicant, null))
        .isInstanceOf(ForbiddenException.class);
  }

  @Test
  void aStaleCaseVersionIsRefused() {
    DecideReferralRequest stale = new DecideReferralRequest(DecisionOutcome.REFERRED, 9L, null, null, null);
    assertThatThrownBy(() -> service.decide(referral.getId(), stale, analyst, null))
        .isInstanceOfSatisfying(ApiException.class, e -> assertThat(e.getCode()).isEqualTo("OPTIMISTIC_LOCK_CONFLICT"));
  }

  @Test
  void approvalNeedsTheGatesAndMovesTheApplicationToApproved() {
    service.decide(referral.getId(), request(DecisionOutcome.APPROVED), analyst, null);
    verify(gates).assertApprovalAllowed(application.getId());
    assertThat(application.getLifecycleState()).isEqualTo(LifecycleState.APPROVED);
    assertThat(referral.isOpen()).isFalse();
    verify(events, org.mockito.Mockito.times(2)).record(any());
  }

  @Test
  void anApprovalRefusedByTheGatesChangesNothing() {
    org.mockito.Mockito.doThrow(new ApiException(409, "GATE_NOT_PASSED", "no")).when(gates)
        .assertApprovalAllowed(application.getId());
    assertThatThrownBy(() -> service.decide(referral.getId(), request(DecisionOutcome.APPROVED), analyst, null))
        .isInstanceOf(ApiException.class);
    assertThat(application.getLifecycleState()).isEqualTo(LifecycleState.MANUAL_REVIEW);
    verify(decisions, never()).saveAndFlush(any());
  }

  @Test
  void referredKeepsManualReviewAndTheCaseOpen() {
    service.decide(referral.getId(), request(DecisionOutcome.REFERRED), analyst, null);
    assertThat(application.getLifecycleState()).isEqualTo(LifecycleState.MANUAL_REVIEW);
    assertThat(referral.isOpen()).isTrue();
  }

  @Test
  void declineReasonsMustBePlainNonBlankAndShort() {
    for (String bad : new String[] {" ", "<script>", "a > b", "x".repeat(501)}) {
      assertThatThrownBy(() -> service.decide(referral.getId(), request(DecisionOutcome.DECLINED, bad), analyst, null))
          .isInstanceOf(ValidationException.class);
    }
    assertThatThrownBy(() -> service.decide(referral.getId(), request(DecisionOutcome.DECLINED), analyst, null))
        .isInstanceOf(ValidationException.class);
  }

  @Test
  void aDeclineOfAnEligibleStandardProductCreatesTheBasicOfferAndDeclinesTheApplication() {
    eligibleStandardProduct(true);
    var out = service.decide(referral.getId(), request(DecisionOutcome.DECLINED, "We could not verify your address."),
        analyst, null);
    verify(offers).save(any());
    assertThat(application.getLifecycleState()).isEqualTo(LifecycleState.DECLINED);
    assertThat(out.replayed()).isFalse();
  }

  @Test
  void noOfferWhenTheAssessmentIsNotBasicEligible() {
    eligibleStandardProduct(false);
    service.decide(referral.getId(), request(DecisionOutcome.DECLINED, "We could not verify your address."), analyst,
        null);
    verify(offers, never()).save(any());
  }

  @Test
  void aDeclineWithoutTheRequiredReviewIsRefusedBeforeAnythingIsWritten() {
    org.mockito.Mockito.doThrow(new ApiException(409, "VULNERABILITY_REVIEW_REQUIRED", "review")).when(gates)
        .assertDeclineAllowed(any(), any());
    assertThatThrownBy(() -> service.decide(referral.getId(), request(DecisionOutcome.DECLINED, "A reason."), analyst,
        null)).isInstanceOfSatisfying(ApiException.class,
            e -> assertThat(e.getCode()).isEqualTo("VULNERABILITY_REVIEW_REQUIRED"));
    verify(decisions, never()).saveAndFlush(any());
  }
}
