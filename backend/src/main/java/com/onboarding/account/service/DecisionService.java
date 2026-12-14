package com.onboarding.account.service;

import com.onboarding.account.dto.common.FieldViolation;
import com.onboarding.account.dto.common.IdempotencyOutcome;
import com.onboarding.account.dto.decision.DecideOutcome;
import com.onboarding.account.dto.decision.DecideReferralRequest;
import com.onboarding.account.dto.decision.DecideReferralResponse;
import com.onboarding.account.dto.decision.DeclineReasonInput;
import com.onboarding.account.dto.event.RecordEventCommand;
import com.onboarding.account.exception.ApiException;
import com.onboarding.account.exception.NotFoundException;
import com.onboarding.account.exception.ValidationException;
import com.onboarding.account.mapper.ApplicationMapper;
import com.onboarding.account.model.ActorType;
import com.onboarding.account.model.Application;
import com.onboarding.account.model.AuditOutcome;
import com.onboarding.account.model.AuditSeverity;
import com.onboarding.account.model.BasicAccountOffer;
import com.onboarding.account.model.CustomerNotification;
import com.onboarding.account.model.DeclineReason;
import com.onboarding.account.model.DecisionOutcome;
import com.onboarding.account.model.DecisionSource;
import com.onboarding.account.model.EligibilityAssessment;
import com.onboarding.account.model.EventName;
import com.onboarding.account.model.LifecycleState;
import com.onboarding.account.model.OfferStatus;
import com.onboarding.account.model.OnboardingDecision;
import com.onboarding.account.model.Product;
import com.onboarding.account.model.ProductType;
import com.onboarding.account.model.ReferralCase;
import com.onboarding.account.repository.ApplicationRepository;
import com.onboarding.account.repository.BasicAccountOfferRepository;
import com.onboarding.account.repository.CustomerNotificationRepository;
import com.onboarding.account.repository.DeclineReasonRepository;
import com.onboarding.account.repository.EligibilityAssessmentRepository;
import com.onboarding.account.repository.OnboardingDecisionRepository;
import com.onboarding.account.repository.ProductRepository;
import com.onboarding.account.repository.ReferralCaseRepository;
import com.onboarding.account.security.CurrentUser;
import com.onboarding.account.util.CorrelationContext;
import com.onboarding.account.util.TokenHasher;
import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** The accountable analyst decision (Algorithm C). Everything is written in one transaction. */
@Service
public class DecisionService {

  static final String OPERATION = "decideReferral";
  static final int REASON_MAX = 500;

  private final ApplicationAccess access;
  private final ReferralService referrals;
  private final ReferralCaseRepository cases;
  private final ApplicationRepository applications;
  private final OnboardingDecisionRepository decisions;
  private final DeclineReasonRepository reasons;
  private final BasicAccountOfferRepository offers;
  private final EligibilityAssessmentRepository eligibility;
  private final ProductRepository products;
  private final CustomerNotificationRepository notifications;
  private final LifecycleStateMachine stateMachine;
  private final LifecycleGateService gates;
  private final ApplicationEventService events;
  private final IdempotencyService idempotency;
  private final PolicyService policies;
  private final DecisionViewAssembler views;
  private final AuditService audit;
  private final Clock clock;

  public DecisionService(ApplicationAccess access, ReferralService referrals, ReferralCaseRepository cases,
      ApplicationRepository applications, OnboardingDecisionRepository decisions, DeclineReasonRepository reasons,
      BasicAccountOfferRepository offers, EligibilityAssessmentRepository eligibility, ProductRepository products,
      CustomerNotificationRepository notifications, LifecycleStateMachine stateMachine, LifecycleGateService gates,
      ApplicationEventService events, IdempotencyService idempotency, PolicyService policies,
      DecisionViewAssembler views, AuditService audit, Clock clock) {
    this.access = access;
    this.referrals = referrals;
    this.cases = cases;
    this.applications = applications;
    this.decisions = decisions;
    this.reasons = reasons;
    this.offers = offers;
    this.eligibility = eligibility;
    this.products = products;
    this.notifications = notifications;
    this.stateMachine = stateMachine;
    this.gates = gates;
    this.events = events;
    this.idempotency = idempotency;
    this.policies = policies;
    this.views = views;
    this.audit = audit;
    this.clock = clock;
  }

  @Transactional
  public DecideOutcome decide(UUID caseId, DecideReferralRequest request, CurrentUser user, String idempotencyKey) {
    UUID analystId = access.analyst(user);
    ReferralCase referral = referrals.load(caseId);
    String principal = "user:" + user.userId();
    if (idempotencyKey != null) {
      IdempotencyOutcome replay = idempotency.begin(OPERATION, principal, idempotencyKey, hash(caseId, request),
          referral.getApplicationId());
      if (replay.replay()) {
        OnboardingDecision stored = decisions.findById(UUID.fromString(replay.responseReference())).orElseThrow();
        return new DecideOutcome(response(stored, referral), true);
      }
    }
    ReferralService.requireVersion(referral, request.caseVersion());
    Application application = applications.findById(referral.getApplicationId())
        .orElseThrow(() -> new NotFoundException("Application not found"));
    if (!referral.isOpen() || application.getLifecycleState() != LifecycleState.MANUAL_REVIEW) {
      throw new ApiException(409, LifecycleStateMachine.INVALID_STATE_TRANSITION,
          "The case is not waiting for a decision");
    }
    String actor = analystId.toString();
    Instant now = Instant.now(clock).truncatedTo(ChronoUnit.MILLIS);
    DecisionOutcome outcome = request.outcome();
    List<DeclineReasonInput> declineReasons = request.declineReasons() == null ? List.of() : request.declineReasons();
    Optional<EligibilityAssessment> assessment =
        eligibility.findByApplicationIdAndCurrentMarker(application.getId(), EligibilityAssessment.CURRENT);
    boolean offer = false;
    Product basic = null;
    switch (outcome) {
      case APPROVED -> {
        requireNoReasons(declineReasons);
        gates.assertApprovalAllowed(application.getId());
      }
      case REFERRED -> requireNoReasons(declineReasons);
      case DECLINED -> {
        validateReasons(declineReasons);
        gates.assertDeclineAllowed(caseId, request.vulnerabilityReviewId());
        basic = basicOfferProduct(application, assessment);
        offer = basic != null;
      }
      default -> throw new IllegalStateException("Unsupported outcome " + outcome);
    }
    decisions.findByApplicationIdAndCurrentMarker(application.getId(), OnboardingDecision.CURRENT).ifPresent(old -> {
      old.retire();
      decisions.saveAndFlush(old);
    });
    OnboardingDecision decision = decisions.saveAndFlush(new OnboardingDecision(UUID.randomUUID(),
        application.getId(), caseId, analystId, DecisionSource.ANALYST, outcome, now,
        assessment.map(EligibilityAssessment::getRulesetVersionId).orElse(null), request.vulnerabilityReviewId(),
        offer, request.decisionEvidence(), CorrelationContext.current()));
    int order = 1;
    for (DeclineReasonInput r : declineReasons) {
      reasons.save(new DeclineReason(UUID.randomUUID(), decision.getId(), r.reasonText().trim(), order++,
          r.reasonCode()));
    }
    if (basic != null) {
      offers.save(new BasicAccountOffer(UUID.randomUUID(), decision.getId(), basic.getId(), OfferStatus.OFFERED, now));
    }
    switch (outcome) {
      case APPROVED -> stateMachine.transition(application, LifecycleState.APPROVED, actor);
      case DECLINED -> stateMachine.transition(application, LifecycleState.DECLINED, actor);
      default -> referral.underReview(actor);
    }
    if (outcome != DecisionOutcome.REFERRED) {
      referral.decided(now, actor);
      for (ReferralCase other : cases.findByApplicationIdAndOpenMarker(application.getId(), ReferralCase.OPEN)) {
        if (!other.getId().equals(caseId)) {
          other.closed(now, actor);
          cases.save(other);
        }
      }
    }
    cases.saveAndFlush(referral);
    applications.saveAndFlush(application);
    events.record(new RecordEventCommand(application.getId(), EventName.REFERRAL_DECIDED, ActorType.ANALYST, actor,
        referral.getCaseReference(), null, null, null, null, decision.getId().toString()));
    events.record(new RecordEventCommand(application.getId(), EventName.DECISION_ISSUED, ActorType.ANALYST, actor,
        referral.getCaseReference(), null, null, null, null, decision.getId().toString()));
    if (outcome != DecisionOutcome.REFERRED) {
      notifications.save(new CustomerNotification(application.getId(), "DECISION_ISSUED",
          decision.getId().toString(), now, CorrelationContext.current()));
    }
    audit.record(ActorType.ANALYST, actor, "REFERRAL_DECIDED", AuditSeverity.INFO, "onboarding_decision",
        decision.getId().toString(), AuditOutcome.SUCCESS, outcome.name());
    if (idempotencyKey != null) {
      idempotency.complete(OPERATION, principal, idempotencyKey, 201, decision.getId().toString());
    }
    return new DecideOutcome(response(decision, referral), false);
  }

  private DecideReferralResponse response(OnboardingDecision decision, ReferralCase referral) {
    Application application = applications.findById(decision.getApplicationId()).orElseThrow();
    return new DecideReferralResponse(views.view(decision, false), ApplicationMapper.toResponse(application),
        referrals.summary(referral));
  }

  /** The basic account is offered for a standard product when the assessment allows it and policy says so. */
  private Product basicOfferProduct(Application application, Optional<EligibilityAssessment> assessment) {
    Product product = products.findById(application.getProductId()).orElseThrow();
    boolean standard = product.getProductType() == ProductType.CURRENT || product.getProductType() == ProductType.SAVINGS;
    if (!standard || assessment.isEmpty() || !assessment.get().isBasicAccountEligible()
        || !policies.getBoolean(PolicyService.BASIC_ACCOUNT_OFFER)) {
      return null;
    }
    return products.findByActiveTrueAndProductType(ProductType.BASIC_BANK).stream().findFirst().orElse(null);
  }

  private static void requireNoReasons(List<DeclineReasonInput> reasons) {
    if (!reasons.isEmpty()) {
      throw new ValidationException("Decline reasons are only for a decline", List.of(
          new FieldViolation("declineReasons", "INVALID", "declineReasons must be empty unless the outcome is DECLINED")));
    }
  }

  static void validateReasons(List<DeclineReasonInput> reasons) {
    List<FieldViolation> errors = new ArrayList<>();
    if (reasons.isEmpty()) {
      errors.add(new FieldViolation("declineReasons", "REQUIRED", "At least one decline reason is required"));
    }
    for (int i = 0; i < reasons.size(); i++) {
      String text = reasons.get(i).reasonText();
      String field = "declineReasons[" + i + "].reasonText";
      if (text == null || text.isBlank()) {
        errors.add(new FieldViolation(field, "REQUIRED", "Give the reason in plain language"));
      } else if (text.trim().length() > REASON_MAX) {
        errors.add(new FieldViolation(field, "TOO_LONG", "A reason can be at most " + REASON_MAX + " characters"));
      } else if (text.contains("<") || text.contains(">")) {
        errors.add(new FieldViolation(field, "INVALID", "A reason must be plain text without angle brackets"));
      }
    }
    if (!errors.isEmpty()) {
      throw new ValidationException("The decline reasons are not valid", errors);
    }
  }

  private static String hash(UUID caseId, DecideReferralRequest r) {
    StringBuilder b = new StringBuilder().append(caseId).append('|').append(r.outcome()).append('|')
        .append(r.caseVersion()).append('|').append(r.vulnerabilityReviewId()).append('|')
        .append(r.decisionEvidence());
    if (r.declineReasons() != null) {
      r.declineReasons().forEach(d -> b.append('|').append(d.reasonText()).append(':').append(d.reasonCode()));
    }
    return TokenHasher.sha256Hex(b.toString());
  }
}
