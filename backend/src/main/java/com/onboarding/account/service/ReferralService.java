package com.onboarding.account.service;

import com.onboarding.account.adapter.CaseManagementPort;
import com.onboarding.account.dto.application.EligibilityOutcome;
import com.onboarding.account.dto.common.FieldViolation;
import com.onboarding.account.dto.common.PageResponse;
import com.onboarding.account.dto.referral.AssignReferralRequest;
import com.onboarding.account.dto.referral.RecordVulnerabilityReviewRequest;
import com.onboarding.account.dto.referral.ReferralAssignmentResponse;
import com.onboarding.account.dto.referral.ReferralCaseDetailResponse;
import com.onboarding.account.dto.referral.ReferralCaseSummary;
import com.onboarding.account.dto.referral.VulnerabilityReviewResponse;
import com.onboarding.account.dto.status.ScreeningEvidenceResponse;
import com.onboarding.account.exception.ApiException;
import com.onboarding.account.exception.NotFoundException;
import com.onboarding.account.exception.ValidationException;
import com.onboarding.account.mapper.ApplicationMapper;
import com.onboarding.account.mapper.IdentityMapper;
import com.onboarding.account.model.Application;
import com.onboarding.account.model.AuditOutcome;
import com.onboarding.account.model.AuditSeverity;
import com.onboarding.account.model.CaseStatus;
import com.onboarding.account.model.OnboardingAnalyst;
import com.onboarding.account.model.RiskAssessment;
import com.onboarding.account.model.ScreeningResult;
import com.onboarding.account.model.VulnerabilityMarker;
import com.onboarding.account.model.VulnerabilityReview;
import com.onboarding.account.repository.ApplicationRepository;
import com.onboarding.account.repository.EligibilityAssessmentRepository;
import com.onboarding.account.repository.IdentityVerificationRepository;
import com.onboarding.account.repository.OnboardingAnalystRepository;
import com.onboarding.account.repository.OnboardingDecisionRepository;
import com.onboarding.account.repository.RiskAssessmentRepository;
import com.onboarding.account.repository.RulesetVersionRepository;
import com.onboarding.account.repository.ScreeningResultRepository;
import com.onboarding.account.repository.VulnerabilityMarkerRepository;
import com.onboarding.account.repository.VulnerabilityReviewRepository;
import com.onboarding.account.security.CurrentUser;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import com.onboarding.account.dto.event.RecordEventCommand;
import com.onboarding.account.dto.work.EnqueueWorkCommand;
import com.onboarding.account.model.ActorType;
import com.onboarding.account.model.EventName;
import com.onboarding.account.model.ReferralCase;
import com.onboarding.account.model.ReferralCaseAssignment;
import com.onboarding.account.model.ReferralTrigger;
import com.onboarding.account.model.WorkType;
import com.onboarding.account.repository.ReferralCaseAssignmentRepository;
import com.onboarding.account.repository.ReferralCaseRepository;
import com.onboarding.account.util.CorrelationContext;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Raises referral cases. The decision target date comes from policy {@code referral.decision_target.hours}; when
 * that is unset nothing is raised ({@code POLICY_NOT_CONFIGURED}) so a case never exists without a target.
 */
@Service
public class ReferralService {

  public static final String SYSTEM_ACTOR = "system";
  static final String REFERENCE_PREFIX = "RC-";

  private final ReferralCaseRepository cases;
  private final ReferralCaseAssignmentRepository assignments;
  private final ApplicationEventService events;
  private final WorkItemService workItems;
  private final PolicyService policies;
  private final ApplicationAccess access;
  private final ApplicationRepository applications;
  private final OnboardingAnalystRepository analysts;
  private final VulnerabilityMarkerRepository markers;
  private final VulnerabilityReviewRepository reviews;
  private final IdentityVerificationRepository verifications;
  private final ScreeningResultRepository screening;
  private final RiskAssessmentRepository risks;
  private final EligibilityAssessmentRepository eligibility;
  private final RulesetVersionRepository rulesets;
  private final OnboardingDecisionRepository decisions;
  private final DecisionViewAssembler decisionViews;
  private final PagingService paging;
  private final AuditService audit;
  private final Clock clock;

  public ReferralService(ReferralCaseRepository cases, ReferralCaseAssignmentRepository assignments,
      ApplicationEventService events, WorkItemService workItems, PolicyService policies, ApplicationAccess access,
      ApplicationRepository applications, OnboardingAnalystRepository analysts, VulnerabilityMarkerRepository markers,
      VulnerabilityReviewRepository reviews, IdentityVerificationRepository verifications,
      ScreeningResultRepository screening, RiskAssessmentRepository risks,
      EligibilityAssessmentRepository eligibility, RulesetVersionRepository rulesets,
      OnboardingDecisionRepository decisions, DecisionViewAssembler decisionViews, PagingService paging,
      AuditService audit, Clock clock) {
    this.access = access;
    this.applications = applications;
    this.analysts = analysts;
    this.markers = markers;
    this.reviews = reviews;
    this.verifications = verifications;
    this.screening = screening;
    this.risks = risks;
    this.eligibility = eligibility;
    this.rulesets = rulesets;
    this.decisions = decisions;
    this.decisionViews = decisionViews;
    this.paging = paging;
    this.audit = audit;
    this.cases = cases;
    this.assignments = assignments;
    this.events = events;
    this.workItems = workItems;
    this.policies = policies;
    this.clock = clock;
  }

  /** Opens a case (or returns the one already open for this trigger), queues a CASE_SYNC item and records the event. */
  @Transactional
  public ReferralCase raise(UUID applicationId, ReferralTrigger trigger, String reason) {
    int hours = policies.getInt(PolicyService.REFERRAL_DECISION_TARGET_HOURS);
    Instant target = now().plus(Duration.ofHours(hours));
    Optional<ReferralCase> existing =
        cases.findByApplicationIdAndTriggerTypeAndOpenMarker(applicationId, trigger, ReferralCase.OPEN);
    if (existing.isPresent()) {
      return existing.get();
    }
    return open(applicationId, trigger, reason, nextReference(), target, null);
  }

  /** Seed entry point: fixed reference and target, already mirrored to case management (no CASE_SYNC item). */
  @Transactional
  public ReferralCase raiseSeeded(UUID applicationId, ReferralTrigger trigger, String reason, String reference,
      Instant target, String caseManagementReference) {
    return cases.findByCaseReference(reference)
        .orElseGet(() -> open(applicationId, trigger, reason, reference, target, caseManagementReference));
  }

  @Transactional
  public void recordAssignment(UUID caseId, UUID analystId, String assignedBy, String reason) {
    ReferralCase c = cases.findById(caseId).orElseThrow();
    if (assignments.findByReferralCaseIdAndActiveMarker(caseId, ReferralCaseAssignment.ACTIVE).isPresent()) {
      return;
    }
    assignments.saveAndFlush(
        new ReferralCaseAssignment(UUID.randomUUID(), caseId, analystId, now(), assignedBy, reason));
    c.assigned(assignedBy);
    cases.save(c);
  }

  /** What to send to case management; empty when the case is already mirrored. */
  @Transactional(readOnly = true)
  public Optional<CaseManagementPort.CaseRequest> syncRequest(UUID caseId) {
    return cases.findById(caseId).filter(c -> c.getCaseManagementReference() == null)
        .map(c -> new CaseManagementPort.CaseRequest(c.getCaseReference(), c.getApplicationId(), c.getTriggerType(),
            c.getDecisionTargetAt()));
  }

  @Transactional
  public void linkCaseManagement(UUID caseId, String reference) {
    cases.findById(caseId).ifPresent(c -> c.linkCaseManagement(reference, SYSTEM_ACTOR));
  }

  @Transactional(readOnly = true)
  public List<ReferralCase> openCases(UUID applicationId) {
    return cases.findByApplicationIdAndOpenMarker(applicationId, ReferralCase.OPEN);
  }

  private ReferralCase open(UUID applicationId, ReferralTrigger trigger, String reason, String reference,
      Instant target, String caseManagementReference) {
    ReferralCase created = new ReferralCase(UUID.randomUUID(), reference, applicationId, trigger, target,
        CorrelationContext.current(), SYSTEM_ACTOR);
    if (caseManagementReference != null) {
      created.linkCaseManagement(caseManagementReference, SYSTEM_ACTOR);
    }
    ReferralCase saved = cases.saveAndFlush(created);
    String cause = trigger.name() + (reason == null ? "" : ": " + reason);
    events.record(new RecordEventCommand(applicationId, EventName.REFERRAL_RAISED, ActorType.SYSTEM, null,
        cause.substring(0, Math.min(120, cause.length())), null, null, null, null, saved.getCaseReference()));
    if (caseManagementReference == null) {
      workItems.enqueue(new EnqueueWorkCommand(WorkType.CASE_SYNC, applicationId, saved.getId(), null,
          "case-sync-" + saved.getId(), null));
    }
    return saved;
  }

  /** {@code RC-nnnn}, one above the highest number in use. */
  private String nextReference() {
    int highest = 1000;
    for (ReferralCase c : cases.findByCaseReferenceStartingWith(REFERENCE_PREFIX)) {
      String digits = c.getCaseReference().substring(REFERENCE_PREFIX.length());
      if (digits.chars().allMatch(Character::isDigit) && !digits.isEmpty() && digits.length() < 9) {
        highest = Math.max(highest, Integer.parseInt(digits));
      }
    }
    return String.format(Locale.ROOT, "%s%04d", REFERENCE_PREFIX, highest + 1);
  }

  private Instant now() {
    return Instant.now(clock).truncatedTo(ChronoUnit.MILLIS);
  }

  // ---------------------------------------------------------------- FR-005 queue, detail, assignment, review

  /** The queue, ordered by decision target; open cases only unless a status or ids are given. */
  @Transactional(readOnly = true)
  public PageResponse<ReferralCaseSummary> list(CurrentUser user, CaseStatus status, ReferralTrigger trigger,
      Boolean assignedToMe, List<UUID> ids, Integer page, Integer size) {
    UUID analyst = access.analyst(user);
    Pageable pageable = paging.pageable(page, size,
        Sort.by(Sort.Order.asc("decisionTargetAt"), Sort.Order.asc("caseReference")));
    List<UUID> batch = ids == null || ids.isEmpty() ? null : paging.batchIds(ids);
    List<UUID> mine = Boolean.TRUE.equals(assignedToMe)
        ? assignments.findByAnalystIdAndActiveMarker(analyst, ReferralCaseAssignment.ACTIVE).stream()
            .map(ReferralCaseAssignment::getReferralCaseId).toList()
        : null;
    Specification<ReferralCase> spec = (root, query, cb) -> {
      List<jakarta.persistence.criteria.Predicate> p = new ArrayList<>();
      if (batch != null) {
        p.add(root.get("id").in(batch));
      }
      if (status != null) {
        p.add(cb.equal(root.get("caseStatus"), status));
      } else if (batch == null) {
        p.add(cb.isNotNull(root.get("openMarker")));
      }
      if (trigger != null) {
        p.add(cb.equal(root.get("triggerType"), trigger));
      }
      if (mine != null) {
        p.add(mine.isEmpty() ? cb.disjunction() : root.get("id").in(mine));
      }
      return cb.and(p.toArray(new jakarta.persistence.criteria.Predicate[0]));
    };
    Page<ReferralCase> found = cases.findAll(spec, pageable);
    return new PageResponse<>(found.getContent().stream().map(this::summary).toList(), pageable.getPageNumber(),
        pageable.getPageSize(), found.getTotalElements());
  }

  @Transactional(readOnly = true)
  public ReferralCaseDetailResponse detail(UUID caseId, CurrentUser user) {
    access.analyst(user);
    return detailOf(load(caseId));
  }

  /** Closes the active assignment and opens the next, so at most one is active. */
  @Transactional
  public ReferralCaseDetailResponse assign(UUID caseId, AssignReferralRequest request, CurrentUser user) {
    UUID actor = access.analyst(user);
    ReferralCase c = load(caseId);
    requireVersion(c, request.caseVersion());
    if (!c.isOpen()) {
      throw new ApiException(409, LifecycleStateMachine.INVALID_STATE_TRANSITION, "The case is already decided");
    }
    OnboardingAnalyst target = analysts.findById(request.analystId())
        .filter(OnboardingAnalyst::isActive)
        .orElseThrow(() -> new ValidationException("The analyst is not available", List.of(
            new FieldViolation("analystId", "INVALID", "analystId must be an active onboarding analyst"))));
    Instant at = now();
    assignments.findByReferralCaseIdAndActiveMarker(caseId, ReferralCaseAssignment.ACTIVE).ifPresent(active -> {
      active.unassign(at);
      assignments.saveAndFlush(active);
    });
    assignments.saveAndFlush(new ReferralCaseAssignment(UUID.randomUUID(), caseId, target.getId(), at,
        actor.toString(), request.assignmentReason()));
    c.assigned(actor.toString());
    cases.saveAndFlush(c);
    audit.record(ActorType.ANALYST, actor.toString(), "REFERRAL_ASSIGNED", AuditSeverity.INFO, "referral_case",
        caseId.toString(), AuditOutcome.SUCCESS, null);
    return detailOf(c);
  }

  /** The reviewer is the signed-in analyst. */
  @Transactional
  public VulnerabilityReviewResponse recordVulnerabilityReview(UUID caseId, RecordVulnerabilityReviewRequest request,
      CurrentUser user) {
    UUID actor = access.analyst(user);
    ReferralCase c = load(caseId);
    if (!c.isOpen()) {
      throw new ApiException(409, LifecycleStateMachine.INVALID_STATE_TRANSITION, "The case is already decided");
    }
    VulnerabilityMarker marker = markers.findById(request.vulnerabilityMarkerId())
        .filter(m -> m.getApplicationId().equals(c.getApplicationId()))
        .orElseThrow(() -> new ValidationException("The support need is not on this application", List.of(
            new FieldViolation("vulnerabilityMarkerId", "INVALID", "The marker does not belong to this case"))));
    if (!marker.isConsented() || marker.getRevokedAt() != null) {
      throw new ValidationException("The support need is no longer consented", List.of(
          new FieldViolation("vulnerabilityMarkerId", "INVALID", "The marker is not consented")));
    }
    VulnerabilityReview saved = reviews.saveAndFlush(new VulnerabilityReview(UUID.randomUUID(), marker.getId(),
        c.getApplicationId(), caseId, actor, now(), request.reviewOutcome(), request.reviewNote()));
    c.underReview(actor.toString());
    cases.saveAndFlush(c);
    audit.record(ActorType.ANALYST, actor.toString(), "VULNERABILITY_REVIEWED", AuditSeverity.INFO, "referral_case",
        caseId.toString(), AuditOutcome.SUCCESS, null);
    return toResponse(saved);
  }

  public ReferralCase load(UUID caseId) {
    return cases.findById(caseId).orElseThrow(() -> new NotFoundException("Referral case not found"));
  }

  static void requireVersion(ReferralCase c, Long expected) {
    long actual = c.getVersion() == null ? 0L : c.getVersion();
    if (expected == null || expected != actual) {
      throw new ApiException(409, "OPTIMISTIC_LOCK_CONFLICT", "The case changed; reload it and try again");
    }
  }

  @Transactional(readOnly = true)
  public ReferralCaseSummary summary(ReferralCase c) {
    UUID current = assignments.findByReferralCaseIdAndActiveMarker(c.getId(), ReferralCaseAssignment.ACTIVE)
        .map(ReferralCaseAssignment::getAnalystId).orElse(null);
    boolean consented = markers.findByApplicationIdAndRevokedAtIsNullOrderBySupportNeedCategoryAsc(
        c.getApplicationId()).stream().anyMatch(VulnerabilityMarker::isConsented);
    return new ReferralCaseSummary(c.getId(), c.getCaseReference(), c.getApplicationId(), c.getTriggerType(),
        c.getCaseStatus(), c.getDecisionTargetAt(), current, consented, c.getCreatedAt(),
        c.getVersion() == null ? 0L : c.getVersion());
  }

  private ReferralCaseDetailResponse detailOf(ReferralCase c) {
    UUID applicationId = c.getApplicationId();
    Application application = applications.findById(applicationId)
        .orElseThrow(() -> new NotFoundException("Application not found"));
    var identity = verifications.findByApplicationIdAndCurrentMarker(applicationId,
        com.onboarding.account.model.IdentityVerification.CURRENT).map(IdentityMapper::toResponse).orElse(null);
    EligibilityOutcome outcome = eligibility.findByApplicationIdAndCurrentMarker(applicationId,
        com.onboarding.account.model.EligibilityAssessment.CURRENT)
        .map(e -> ApplicationMapper.toOutcome(e, rulesets.findById(e.getRulesetVersionId())
            .map(com.onboarding.account.model.RulesetVersion::getVersionLabel).orElse(null)))
        .orElse(null);
    Map<UUID, String> names = analysts.findAll().stream()
        .collect(Collectors.toMap(OnboardingAnalyst::getId, OnboardingAnalyst::getDisplayName));
    List<ReferralAssignmentResponse> history = assignments.findByReferralCaseIdOrderByAssignedAtAsc(c.getId()).stream()
        .map(a -> new ReferralAssignmentResponse(a.getId(), a.getAnalystId(), names.get(a.getAnalystId()),
            a.getAssignedAt(), a.getUnassignedAt(), a.getAssignedBy(), a.getAssignmentReason())).toList();
    var support = markers.findByApplicationIdAndRevokedAtIsNullOrderBySupportNeedCategoryAsc(applicationId).stream()
        .map(m -> new com.onboarding.account.dto.application.VulnerabilityMarkerResponse(m.getId(), m.getApplicantId(),
            m.getApplicationId(), m.getSupportNeedCategory(), m.getSupportNeedNote(), m.isConsented(),
            m.getConsentedAt(), m.getRevokedAt())).toList();
    var reviewList = reviews.findByReferralCaseIdOrderByReviewedAtAsc(c.getId()).stream()
        .map(ReferralService::toResponse).toList();
    var decisionList = decisions.findByApplicationIdOrderByDecidedAtDesc(applicationId).stream()
        .map(d -> decisionViews.view(d, false)).toList();
    return new ReferralCaseDetailResponse(summary(c), ApplicationMapper.toResponse(application), identity,
        evidence(applicationId), outcome, history, support, reviewList, decisionList, c.getCaseManagementReference());
  }

  private ScreeningEvidenceResponse evidence(UUID applicationId) {
    Optional<ScreeningResult> latest = screening.findFirstByApplicationIdOrderByScreenedAtDescIdDesc(applicationId);
    if (latest.isEmpty()) {
      return null;
    }
    var rows = screening.findByApplicationIdAndRunReference(applicationId, latest.get().getRunReference()).stream()
        .sorted(Comparator.comparing(ScreeningResult::getScreeningType)).map(IdentityMapper::toResponse).toList();
    Optional<RiskAssessment> risk = risks.findByApplicationIdAndCurrentMarker(applicationId, RiskAssessment.CURRENT);
    return new ScreeningEvidenceResponse(applicationId, rows, risk.map(IdentityMapper::toResponse).orElse(null),
        risk.map(RiskAssessment::getAssessedAt).orElse(null));
  }

  static VulnerabilityReviewResponse toResponse(VulnerabilityReview r) {
    return new VulnerabilityReviewResponse(r.getId(), r.getVulnerabilityMarkerId(), r.getApplicationId(),
        r.getReferralCaseId(), r.getAnalystId(), r.getReviewedAt(), r.getReviewOutcome(), r.getReviewNote());
  }
}
