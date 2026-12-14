package com.onboarding.account.service;

import com.onboarding.account.dto.common.FieldViolation;
import com.onboarding.account.dto.common.PageResponse;
import com.onboarding.account.dto.decision.DecisionResponse;
import com.onboarding.account.dto.status.ApplicationStatusResponse;
import com.onboarding.account.exception.NotFoundException;
import com.onboarding.account.exception.ValidationException;
import com.onboarding.account.model.OnboardingDecision;
import com.onboarding.account.repository.ApplicationRepository;
import com.onboarding.account.repository.OnboardingDecisionRepository;
import com.onboarding.account.model.Application;
import com.onboarding.account.model.IdentityVerification;
import com.onboarding.account.model.LifecycleState;
import com.onboarding.account.model.ProgressState;
import com.onboarding.account.model.ReferralCase;
import com.onboarding.account.model.RiskAssessment;
import com.onboarding.account.model.WorkItem;
import com.onboarding.account.model.WorkStatus;
import com.onboarding.account.model.WorkType;
import com.onboarding.account.repository.IdentityVerificationRepository;
import com.onboarding.account.repository.ReferralCaseRepository;
import com.onboarding.account.repository.RiskAssessmentRepository;
import com.onboarding.account.repository.WorkItemRepository;
import com.onboarding.account.security.CurrentUser;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * The applicant's progress view. It never reads a match type or a rating to decide what to show: it reports
 * progress states only (a screening hit appears as {@code NEEDS_REVIEW} through the open referral).
 */
@Service
@Transactional(readOnly = true)
public class StatusService {

  private final ApplicationAccess access;
  private final IdentityVerificationRepository verifications;
  private final RiskAssessmentRepository risks;
  private final ReferralCaseRepository cases;
  private final WorkItemRepository workItems;
  private final OnboardingDecisionRepository decisions;
  private final ApplicationRepository applications;
  private final DecisionViewAssembler decisionViews;
  private final PagingService paging;

  public StatusService(ApplicationAccess access, IdentityVerificationRepository verifications,
      RiskAssessmentRepository risks, ReferralCaseRepository cases, WorkItemRepository workItems,
      OnboardingDecisionRepository decisions, ApplicationRepository applications,
      DecisionViewAssembler decisionViews, PagingService paging) {
    this.decisions = decisions;
    this.applications = applications;
    this.decisionViews = decisionViews;
    this.paging = paging;
    this.access = access;
    this.verifications = verifications;
    this.risks = risks;
    this.cases = cases;
    this.workItems = workItems;
  }

  public ApplicationStatusResponse getStatus(UUID applicationId, CurrentUser user) {
    Application application = access.readable(applicationId, user);
    LifecycleState state = application.getLifecycleState();
    Optional<IdentityVerification> verification =
        verifications.findByApplicationIdAndCurrentMarker(applicationId, IdentityVerification.CURRENT);
    Optional<RiskAssessment> risk = risks.findByApplicationIdAndCurrentMarker(applicationId, RiskAssessment.CURRENT);
    List<ReferralCase> open = cases.findByApplicationIdAndOpenMarker(applicationId, ReferralCase.OPEN);
    List<WorkItem> work = workItems.findByApplicationIdAndWorkTypeIn(applicationId,
        List.of(WorkType.IDENTITY_CHECK, WorkType.SCREENING_RUN));

    Instant replyBy = open.stream().map(ReferralCase::getDecisionTargetAt).min(Comparator.naturalOrder()).orElse(null);
    Instant updated = application.getUpdatedAt();
    for (Instant candidate : List.of(verification.map(IdentityVerification::getUpdatedAt).orElse(updated),
        risk.map(RiskAssessment::getUpdatedAt).orElse(updated))) {
      if (candidate.isAfter(updated)) {
        updated = candidate;
      }
    }
    return new ApplicationStatusResponse(applicationId, application.getApplicationReference(), state, label(state),
        identityProgress(verification, state), checksProgress(state, risk.isPresent(), !open.isEmpty()),
        !open.isEmpty(), replyBy, delayed(state, work), updated);
  }

  private static ProgressState identityProgress(Optional<IdentityVerification> verification, LifecycleState state) {
    if (verification.isEmpty()) {
      return state == LifecycleState.IDENTITY_PENDING ? ProgressState.IN_PROGRESS : ProgressState.NOT_STARTED;
    }
    return switch (verification.get().getVerificationResult()) {
      case PASSED -> ProgressState.COMPLETED;
      case FAILED -> ProgressState.NEEDS_REVIEW;
      case PENDING, UNAVAILABLE -> ProgressState.IN_PROGRESS;
    };
  }

  private static ProgressState checksProgress(LifecycleState state, boolean assessed, boolean referralOpen) {
    if (referralOpen && assessed) {
      return ProgressState.NEEDS_REVIEW;
    }
    if (assessed) {
      return ProgressState.COMPLETED;
    }
    return state == LifecycleState.SCREENING ? ProgressState.IN_PROGRESS : ProgressState.NOT_STARTED;
  }

  private static boolean delayed(LifecycleState state, List<WorkItem> work) {
    WorkType relevant = switch (state) {
      case IDENTITY_PENDING -> WorkType.IDENTITY_CHECK;
      case SCREENING -> WorkType.SCREENING_RUN;
      default -> null;
    };
    return relevant != null && work.stream().anyMatch(w -> w.getWorkType() == relevant
        && (w.getWorkStatus() == WorkStatus.RETRY_WAIT || w.getWorkStatus() == WorkStatus.FAILED));
  }

  private static String label(LifecycleState state) {
    return switch (state) {
      case STARTED -> "Application started";
      case DETAILS_CAPTURED -> "Your details are saved";
      case IDENTITY_PENDING -> "Checking your identity";
      case SCREENING -> "Running our checks";
      case MANUAL_REVIEW -> "With our review team";
      case APPROVED -> "Approved";
      case ACCOUNT_OPENED -> "Account opened";
      case DECLINED -> "Decision made";
      case ABANDONED -> "Application closed";
    };
  }

  /**
   * Decisions for one application, or a batch by id. Applicants see their own only, without the analyst, the
   * decision source or the review; analysts see everything.
   */
  public PageResponse<DecisionResponse> listDecisions(CurrentUser user, UUID applicationId, List<UUID> ids,
      Integer page, Integer size) {
    boolean applicantView = !user.isAnalyst();
    if (ids != null && !ids.isEmpty()) {
      List<UUID> batch = paging.batchIds(ids);
      List<OnboardingDecision> found = decisions.findByIdIn(batch).stream().filter(d -> visible(d, user)).toList();
      List<DecisionResponse> items = batch.stream()
          .flatMap(id -> found.stream().filter(d -> d.getId().equals(id)))
          .map(d -> decisionViews.view(d, applicantView)).toList();
      return new PageResponse<>(items, 0, Math.max(items.size(), 1), items.size());
    }
    if (applicationId == null) {
      throw new ValidationException("applicationId or ids is required", List.of(
          new FieldViolation("applicationId", "REQUIRED", "applicationId or ids is required")));
    }
    access.readable(applicationId, user);
    var pageable = paging.pageable(page, size, org.springframework.data.domain.Sort.unsorted());
    List<OnboardingDecision> all = decisions.findByApplicationIdOrderByDecidedAtDesc(applicationId);
    int from = Math.min(all.size(), pageable.getPageNumber() * pageable.getPageSize());
    int to = Math.min(all.size(), from + pageable.getPageSize());
    return new PageResponse<>(all.subList(from, to).stream().map(d -> decisionViews.view(d, applicantView)).toList(),
        pageable.getPageNumber(), pageable.getPageSize(), all.size());
  }

  public DecisionResponse getDecision(UUID decisionId, CurrentUser user) {
    OnboardingDecision d = decisions.findById(decisionId).orElseThrow(() -> new NotFoundException("Decision not found"));
    access.readable(d.getApplicationId(), user);
    return decisionViews.view(d, !user.isAnalyst());
  }

  private boolean visible(OnboardingDecision d, CurrentUser user) {
    return user.isAnalyst() || applications.findById(d.getApplicationId())
        .map(a -> a.getApplicantId().equals(user.principalId())).orElse(false);
  }
}
