package com.onboarding.account.service;

import com.onboarding.account.dto.event.RecordEventCommand;
import com.onboarding.account.dto.work.EnqueueWorkCommand;
import com.onboarding.account.model.ActorType;
import com.onboarding.account.model.Application;
import com.onboarding.account.model.DocumentType;
import com.onboarding.account.model.DocumentValidationStatus;
import com.onboarding.account.model.EventName;
import com.onboarding.account.model.IdentityDocument;
import com.onboarding.account.model.IdentityMethod;
import com.onboarding.account.model.IdentityResult;
import com.onboarding.account.model.IdentityVerification;
import com.onboarding.account.model.LifecycleState;
import com.onboarding.account.model.MatchOutcome;
import com.onboarding.account.model.ReferralCase;
import com.onboarding.account.model.ReferralTrigger;
import com.onboarding.account.model.RiskAssessment;
import com.onboarding.account.model.RiskRating;
import com.onboarding.account.model.ScreeningResult;
import com.onboarding.account.model.ScreeningType;
import com.onboarding.account.model.WorkType;
import com.onboarding.account.repository.ApplicationRepository;
import com.onboarding.account.repository.IdentityDocumentRepository;
import com.onboarding.account.repository.IdentityVerificationRepository;
import com.onboarding.account.repository.RiskAssessmentRepository;
import com.onboarding.account.repository.ScreeningResultRepository;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Development seed for the identity and screening personas. Each step moves an application that is still in
 * DETAILS_CAPTURED through the state machine, so a re-run changes nothing.
 */
@Service
public class IdentityScreeningSeedService {

  /** What the persona's screening looked like. */
  public enum Screening { NONE, CLEAR_LOW, CLEAR_MEDIUM, PEP_MEDIUM, CLEAR_HIGH, CLEAR_LOW_VULNERABLE }

  private final ApplicationRepository applications;
  private final IdentityVerificationRepository verifications;
  private final IdentityDocumentRepository documents;
  private final ScreeningResultRepository screeningResults;
  private final RiskAssessmentRepository risks;
  private final LifecycleStateMachine stateMachine;
  private final ReferralService referrals;
  private final ApplicationEventService events;
  private final WorkItemService workItems;
  private final Clock clock;

  public IdentityScreeningSeedService(ApplicationRepository applications,
      IdentityVerificationRepository verifications, IdentityDocumentRepository documents,
      ScreeningResultRepository screeningResults, RiskAssessmentRepository risks, LifecycleStateMachine stateMachine,
      ReferralService referrals, ApplicationEventService events, WorkItemService workItems, Clock clock) {
    this.applications = applications;
    this.verifications = verifications;
    this.documents = documents;
    this.screeningResults = screeningResults;
    this.risks = risks;
    this.stateMachine = stateMachine;
    this.referrals = referrals;
    this.events = events;
    this.workItems = workItems;
    this.clock = clock;
  }

  /** Identity PASSED, application in SCREENING. With {@code queueScreening} a SCREENING_RUN item is queued. */
  @Transactional
  public boolean seedScreening(UUID applicationId, boolean queueScreening) {
    Application application = pending(applicationId);
    if (application == null) {
      return false;
    }
    passIdentity(application);
    stateMachine.transition(application, LifecycleState.SCREENING, ReferralService.SYSTEM_ACTOR);
    applications.save(application);
    if (queueScreening) {
      workItems.enqueue(new EnqueueWorkCommand(WorkType.SCREENING_RUN, applicationId, null, null,
          "seed-screening-" + applicationId, null));
    }
    return true;
  }

  /** Identity PASSED, screening CLEAR and LOW, application APPROVED (jonas.weber, kira.tan). */
  @Transactional
  public boolean seedApproved(UUID applicationId) {
    Application application = pending(applicationId);
    if (application == null) {
      return false;
    }
    passIdentity(application);
    stateMachine.transition(application, LifecycleState.SCREENING, ReferralService.SYSTEM_ACTOR);
    seedScreeningRows(applicationId, MatchOutcome.CLEAR, RiskRating.LOW, 10);
    stateMachine.transition(application, LifecycleState.APPROVED, ReferralService.SYSTEM_ACTOR);
    applications.save(application);
    return true;
  }

  /** Identity FAILED on an expired passport, MANUAL_REVIEW, MEDIUM risk, sanctions and PEP clear (RC-1051). */
  @Transactional
  public boolean seedFailedIdentity(UUID applicationId, String reference, Instant target, UUID analystId) {
    Application application = pending(applicationId);
    if (application == null) {
      return false;
    }
    Instant now = now();
    IdentityVerification v = verifications.saveAndFlush(new IdentityVerification(UUID.randomUUID(), applicationId,
        IdentityResult.PENDING, null, IdentityMethod.DOCUMENT, "seed"));
    v.record(IdentityResult.FAILED, now, "SEED-ID-" + applicationId.toString().substring(0, 8), null,
        "DOCUMENT_EXPIRED");
    verifications.save(v);
    LocalDate expired = LocalDate.ofInstant(now, ZoneOffset.UTC).minusMonths(3);
    documents.save(new IdentityDocument(UUID.randomUUID(), v.getId(), DocumentType.PASSPORT, expired, "seed/passport",
        DocumentValidationStatus.REJECTED, now));
    events.record(RecordEventCommand.of(applicationId, EventName.IDENTITY_FAILED, ActorType.SYSTEM, null));
    seedScreeningRows(applicationId, MatchOutcome.CLEAR, RiskRating.MEDIUM, 50);
    raise(application, ReferralTrigger.FAILED_IDENTITY, "Identity document expired", reference, target, analystId);
    return true;
  }

  /** Identity PASSED, a PEP match, MEDIUM risk (RC-1042). */
  @Transactional
  public boolean seedPep(UUID applicationId, String reference, Instant target, UUID analystId) {
    Application application = pending(applicationId);
    if (application == null) {
      return false;
    }
    passIdentity(application);
    stateMachine.transition(application, LifecycleState.SCREENING, ReferralService.SYSTEM_ACTOR);
    seedScreeningRows(applicationId, MatchOutcome.MATCH, RiskRating.MEDIUM, 55);
    raise(application, ReferralTrigger.PEP, "PEP match", reference, target, analystId);
    return true;
  }

  /** Identity PASSED, HIGH risk (RC-1057). */
  @Transactional
  public boolean seedHighRisk(UUID applicationId, String reference, Instant target) {
    Application application = pending(applicationId);
    if (application == null) {
      return false;
    }
    passIdentity(application);
    stateMachine.transition(application, LifecycleState.SCREENING, ReferralService.SYSTEM_ACTOR);
    seedScreeningRows(applicationId, MatchOutcome.CLEAR, RiskRating.HIGH, 85);
    raise(application, ReferralTrigger.HIGH_RISK, "High risk rating", reference, target, null);
    return true;
  }

  /** Identity PASSED, screening clear, consented vulnerability, decline considered (RC-1060). */
  @Transactional
  public boolean seedVulnerability(UUID applicationId, String reference, Instant target) {
    Application application = pending(applicationId);
    if (application == null) {
      return false;
    }
    passIdentity(application);
    stateMachine.transition(application, LifecycleState.SCREENING, ReferralService.SYSTEM_ACTOR);
    seedScreeningRows(applicationId, MatchOutcome.CLEAR, RiskRating.LOW, 10);
    raise(application, ReferralTrigger.VULNERABILITY_REVIEW, "Consented vulnerability, decline considered",
        reference, target, null);
    return true;
  }

  private Application pending(UUID applicationId) {
    Application application = applications.findById(applicationId).orElseThrow();
    if (application.getLifecycleState() != LifecycleState.DETAILS_CAPTURED) {
      return null;
    }
    stateMachine.transition(application, LifecycleState.IDENTITY_PENDING, ReferralService.SYSTEM_ACTOR);
    return application;
  }

  private void passIdentity(Application application) {
    Instant now = now();
    IdentityVerification v = new IdentityVerification(UUID.randomUUID(), application.getId(), IdentityResult.PENDING,
        null, IdentityMethod.DIGITAL, "seed");
    v.record(IdentityResult.PASSED, now, "SEED-ID-" + application.getId().toString().substring(0, 8),
        "seed-digital", null);
    verifications.save(v);
    events.record(RecordEventCommand.of(application.getId(), EventName.IDENTITY_VERIFIED, ActorType.SYSTEM, null));
  }

  private void seedScreeningRows(UUID applicationId, MatchOutcome pep, RiskRating rating, int score) {
    Instant now = now();
    String run = "seed-" + applicationId;
    Optional<ScreeningResult> done = screeningResults.findFirstByApplicationIdOrderByScreenedAtDescIdDesc(applicationId);
    if (done.isPresent()) {
      return;
    }
    for (ScreeningType type : ScreeningType.values()) {
      screeningResults.save(new ScreeningResult(UUID.randomUUID(), applicationId, type,
          type == ScreeningType.PEP ? pep : MatchOutcome.CLEAR, "SEED-SCR", now, run, "seed"));
    }
    risks.save(new RiskAssessment(UUID.randomUUID(), applicationId, rating, score, rating == RiskRating.HIGH, run,
        now, "seed-risk"));
    events.record(RecordEventCommand.of(applicationId, EventName.SCREENING_COMPLETED, ActorType.SYSTEM, null));
  }

  private void raise(Application application, ReferralTrigger trigger, String reason, String reference,
      Instant target, UUID analystId) {
    ReferralCase c = referrals.raiseSeeded(application.getId(), trigger, reason, reference, target,
        "SBX-CASE-" + reference);
    if (analystId != null) {
      referrals.recordAssignment(c.getId(), analystId, "seed", "Seeded assignment");
    }
    stateMachine.transition(application, LifecycleState.MANUAL_REVIEW, ReferralService.SYSTEM_ACTOR);
    applications.save(application);
  }

  /** Target for a seeded case, counted from now. */
  public Instant daysFromNow(int days) {
    return now().plus(Duration.ofDays(days));
  }

  private Instant now() {
    return Instant.now(clock).truncatedTo(ChronoUnit.MILLIS);
  }
}
