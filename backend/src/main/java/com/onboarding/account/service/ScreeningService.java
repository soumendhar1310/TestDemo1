package com.onboarding.account.service;

import com.onboarding.account.adapter.ScreeningPort;
import com.onboarding.account.dto.event.RecordEventCommand;
import com.onboarding.account.dto.status.ScreeningEvidenceResponse;
import com.onboarding.account.exception.ForbiddenException;
import com.onboarding.account.mapper.IdentityMapper;
import com.onboarding.account.model.ActorType;
import com.onboarding.account.model.Application;
import com.onboarding.account.model.EventName;
import com.onboarding.account.model.LifecycleState;
import com.onboarding.account.model.MatchOutcome;
import com.onboarding.account.model.ReferralTrigger;
import com.onboarding.account.model.RiskAssessment;
import com.onboarding.account.model.RiskRating;
import com.onboarding.account.model.ScreeningResult;
import com.onboarding.account.model.ScreeningType;
import com.onboarding.account.repository.ApplicantRepository;
import com.onboarding.account.repository.ApplicationRepository;
import com.onboarding.account.repository.RiskAssessmentRepository;
import com.onboarding.account.repository.ScreeningResultRepository;
import com.onboarding.account.security.CurrentUser;
import com.onboarding.account.util.CorrelationContext;
import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Backend-only screening: records one result per type and run, concludes the run (risk, event, referral or
 * approval) and serves analyst evidence. There is no operation that starts or changes screening through the API.
 */
@Service
public class ScreeningService {

  private final ScreeningResultRepository results;
  private final RiskAssessmentRepository risks;
  private final ApplicationRepository applications;
  private final ApplicantRepository applicants;
  private final ApplicationAccess access;
  private final RiskService riskService;
  private final ReferralService referrals;
  private final LifecycleStateMachine stateMachine;
  private final ApplicationEventService events;
  private final Clock clock;

  public ScreeningService(ScreeningResultRepository results, RiskAssessmentRepository risks,
      ApplicationRepository applications, ApplicantRepository applicants, ApplicationAccess access,
      RiskService riskService, ReferralService referrals, LifecycleStateMachine stateMachine,
      ApplicationEventService events, Clock clock) {
    this.results = results;
    this.risks = risks;
    this.applications = applications;
    this.applicants = applicants;
    this.access = access;
    this.riskService = riskService;
    this.referrals = referrals;
    this.stateMachine = stateMachine;
    this.events = events;
    this.clock = clock;
  }

  /** The request to send to the port; empty when the application has moved on or this run already concluded. */
  @Transactional(readOnly = true)
  public Optional<ScreeningPort.ScreeningRequest> prepare(UUID applicationId, String runReference) {
    Application application = applications.findById(applicationId).orElse(null);
    if (application == null || application.getLifecycleState() != LifecycleState.SCREENING
        || risks.findByApplicationIdAndRunReference(applicationId, runReference).isPresent()) {
      return Optional.empty();
    }
    String email = applicants.findById(application.getApplicantId()).map(a -> a.getEmail()).orElse(null);
    return Optional.of(new ScreeningPort.ScreeningRequest(applicationId, email, runReference));
  }

  /** Stores one result per type (an existing row of the same run is updated). True when every type is conclusive. */
  @Transactional
  public boolean saveResults(UUID applicationId, String runReference, ScreeningPort.ScreeningOutcome outcome) {
    Instant now = Instant.now(clock).truncatedTo(ChronoUnit.MILLIS);
    List<ScreeningResult> existing = results.findByApplicationIdAndRunReference(applicationId, runReference);
    boolean conclusive = true;
    for (ScreeningType type : ScreeningType.values()) {
      MatchOutcome match = outcome.outcomes().getOrDefault(type, MatchOutcome.UNAVAILABLE);
      conclusive &= match != MatchOutcome.UNAVAILABLE;
      Optional<ScreeningResult> row = existing.stream().filter(r -> r.getScreeningType() == type).findFirst();
      if (row.isPresent()) {
        row.get().apply(match, outcome.providerReference(), now);
        results.save(row.get());
      } else {
        results.save(new ScreeningResult(UUID.randomUUID(), applicationId, type, match,
            outcome.providerReference(), now, runReference, CorrelationContext.current()));
      }
    }
    return conclusive;
  }

  /**
   * Rates the risk, records {@code ScreeningCompleted} and decides the next state. A PEP match, a HIGH rating or
   * a sanctions result that is not CLEAR raises a referral and never reaches APPROVED.
   */
  @Transactional
  public void conclude(UUID applicationId, String runReference, ScreeningPort.ScreeningOutcome outcome) {
    Application application = applications.findById(applicationId).orElse(null);
    if (application == null || application.getLifecycleState() != LifecycleState.SCREENING
        || risks.findByApplicationIdAndRunReference(applicationId, runReference).isPresent()) {
      return;
    }
    RiskAssessment risk = riskService.assess(applicationId, runReference, outcome.riskScore());
    events.record(RecordEventCommand.of(applicationId, EventName.SCREENING_COMPLETED, ActorType.SYSTEM, null));

    MatchOutcome sanctions = outcome.outcomes().getOrDefault(ScreeningType.SANCTIONS, MatchOutcome.UNAVAILABLE);
    MatchOutcome pep = outcome.outcomes().getOrDefault(ScreeningType.PEP, MatchOutcome.UNAVAILABLE);
    boolean pepHit = pep == MatchOutcome.MATCH || pep == MatchOutcome.POTENTIAL_MATCH;
    boolean sanctionsHit = sanctions != MatchOutcome.CLEAR;
    boolean high = risk.getRiskRating() == RiskRating.HIGH;
    if (pepHit) {
      referrals.raise(applicationId, ReferralTrigger.PEP, "PEP match");
    }
    if (high || sanctionsHit) {
      referrals.raise(applicationId, ReferralTrigger.HIGH_RISK, high ? "High risk rating" : "Sanctions review");
    }
    LifecycleState target = pepHit || high || sanctionsHit ? LifecycleState.MANUAL_REVIEW : LifecycleState.APPROVED;
    stateMachine.transition(application, target, ReferralService.SYSTEM_ACTOR);
    applications.save(application);
  }

  /** Analyst only. Applicants never see screening detail. */
  @Transactional(readOnly = true)
  public ScreeningEvidenceResponse evidence(UUID applicationId, CurrentUser user) {
    if (!user.isAnalyst()) {
      throw new ForbiddenException("Screening evidence is available to analysts only");
    }
    access.readable(applicationId, user);
    Optional<ScreeningResult> latest = results.findFirstByApplicationIdOrderByScreenedAtDescIdDesc(applicationId);
    List<ScreeningResult> rows = latest
        .map(l -> results.findByApplicationIdAndRunReference(applicationId, l.getRunReference())).orElse(List.of())
        .stream().sorted(Comparator.comparing(ScreeningResult::getScreeningType)).toList();
    Optional<RiskAssessment> risk = risks.findByApplicationIdAndCurrentMarker(applicationId, RiskAssessment.CURRENT);
    return new ScreeningEvidenceResponse(applicationId, rows.stream().map(IdentityMapper::toResponse).toList(),
        risk.map(IdentityMapper::toResponse).orElse(null), risk.map(RiskAssessment::getAssessedAt).orElse(null));
  }
}
