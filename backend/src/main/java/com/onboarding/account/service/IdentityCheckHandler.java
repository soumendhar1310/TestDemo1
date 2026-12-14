package com.onboarding.account.service;

import com.onboarding.account.adapter.IdentityProviderPort;
import com.onboarding.account.dto.event.RecordEventCommand;
import com.onboarding.account.dto.work.EnqueueWorkCommand;
import com.onboarding.account.dto.work.WorkClaim;
import com.onboarding.account.exception.DependencyUnavailableException;
import com.onboarding.account.model.ActorType;
import com.onboarding.account.model.Application;
import com.onboarding.account.model.DocumentValidationStatus;
import com.onboarding.account.model.EventName;
import com.onboarding.account.model.IdentityDocument;
import com.onboarding.account.model.IdentityMethod;
import com.onboarding.account.model.IdentityResult;
import com.onboarding.account.model.IdentityVerification;
import com.onboarding.account.model.LifecycleState;
import com.onboarding.account.model.ReferralTrigger;
import com.onboarding.account.model.WorkType;
import com.onboarding.account.repository.ApplicantRepository;
import com.onboarding.account.repository.ApplicationRepository;
import com.onboarding.account.repository.IdentityDocumentRepository;
import com.onboarding.account.repository.IdentityVerificationRepository;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Calls the identity provider for a queued check. The provider call happens outside any transaction; the outcome
 * and the state change are then written in one transaction, with the event recorded before the state change.
 * UNAVAILABLE keeps the application in IDENTITY_PENDING and throws so the work item retries.
 */
@Component
public class IdentityCheckHandler implements WorkItemHandler {

  private final ApplicationRepository applications;
  private final ApplicantRepository applicants;
  private final IdentityVerificationRepository verifications;
  private final IdentityDocumentRepository documents;
  private final IdentityProviderPort provider;
  private final ReferralService referrals;
  private final LifecycleStateMachine stateMachine;
  private final ApplicationEventService events;
  private final WorkItemService workItems;
  private final TransactionTemplate tx;
  private final Clock clock;

  public IdentityCheckHandler(ApplicationRepository applications, ApplicantRepository applicants,
      IdentityVerificationRepository verifications, IdentityDocumentRepository documents,
      IdentityProviderPort provider, ReferralService referrals, LifecycleStateMachine stateMachine,
      ApplicationEventService events, WorkItemService workItems, PlatformTransactionManager transactions,
      Clock clock) {
    this.applications = applications;
    this.applicants = applicants;
    this.verifications = verifications;
    this.documents = documents;
    this.provider = provider;
    this.referrals = referrals;
    this.stateMachine = stateMachine;
    this.events = events;
    this.workItems = workItems;
    this.tx = new TransactionTemplate(transactions);
    this.clock = clock;
  }

  @Override
  public WorkType workType() {
    return WorkType.IDENTITY_CHECK;
  }

  @Override
  public void handle(WorkClaim claim) {
    IdentityProviderPort.VerifyRequest request = tx.execute(s -> prepare(claim.applicationId()));
    if (request == null) {
      return;
    }
    IdentityProviderPort.VerifyResult result;
    try {
      result = provider.verify(request);
    } catch (RuntimeException e) {
      result = new IdentityProviderPort.VerifyResult(IdentityResult.UNAVAILABLE, null, null, "PROVIDER_ERROR");
    }
    IdentityProviderPort.VerifyResult outcome = result;
    boolean retry = Boolean.TRUE.equals(tx.execute(s -> record(claim.applicationId(), outcome)));
    if (retry) {
      throw new DependencyUnavailableException("The identity provider is unavailable; it will be retried");
    }
  }

  private IdentityProviderPort.VerifyRequest prepare(UUID applicationId) {
    Application application = applications.findById(applicationId).orElse(null);
    if (application == null || application.getLifecycleState() != LifecycleState.IDENTITY_PENDING) {
      return null;
    }
    IdentityVerification verification = verifications
        .findByApplicationIdAndCurrentMarker(applicationId, IdentityVerification.CURRENT).orElse(null);
    if (verification == null || verification.isResolved()) {
      return null;
    }
    IdentityDocument latest = null;
    if (verification.getMethod() == IdentityMethod.DOCUMENT) {
      List<IdentityDocument> docs = documents.findByIdentityVerificationIdOrderByCapturedAtAsc(verification.getId());
      latest = docs.isEmpty() ? null : docs.get(docs.size() - 1);
    }
    String email = applicants.findById(application.getApplicantId()).map(a -> a.getEmail()).orElse(null);
    return new IdentityProviderPort.VerifyRequest(applicationId, email, verification.getMethod(),
        latest == null ? null : latest.getDocumentType(), latest == null ? null : latest.getExpiryDate(),
        latest == null ? null : latest.getCaptureReference(), today());
  }

  /** Returns true when the item must retry. */
  private Boolean record(UUID applicationId, IdentityProviderPort.VerifyResult result) {
    Application application = applications.findById(applicationId).orElse(null);
    IdentityVerification verification = verifications
        .findByApplicationIdAndCurrentMarker(applicationId, IdentityVerification.CURRENT).orElse(null);
    if (application == null || verification == null || verification.isResolved()
        || application.getLifecycleState() != LifecycleState.IDENTITY_PENDING) {
      return Boolean.FALSE;
    }
    Instant now = Instant.now(clock).truncatedTo(ChronoUnit.MILLIS);
    verification.record(result.result(), now, result.providerReference(), result.evidenceReference(),
        result.failureClassification());
    verifications.save(verification);
    switch (result.result()) {
      case PASSED -> {
        markDocuments(verification, DocumentValidationStatus.ACCEPTED);
        events.record(RecordEventCommand.of(applicationId, EventName.IDENTITY_VERIFIED, ActorType.SYSTEM, null));
        stateMachine.transition(application, LifecycleState.SCREENING, ReferralService.SYSTEM_ACTOR);
        applications.save(application);
        workItems.enqueue(new EnqueueWorkCommand(WorkType.SCREENING_RUN, applicationId, null, null,
            "screening-" + applicationId + "-" + verification.getId(), null));
        return Boolean.FALSE;
      }
      case FAILED -> {
        markDocuments(verification, DocumentValidationStatus.REJECTED);
        events.record(RecordEventCommand.of(applicationId, EventName.IDENTITY_FAILED, ActorType.SYSTEM, null));
        referrals.raise(applicationId, ReferralTrigger.FAILED_IDENTITY, result.failureClassification());
        stateMachine.transition(application, LifecycleState.MANUAL_REVIEW, ReferralService.SYSTEM_ACTOR);
        applications.save(application);
        return Boolean.FALSE;
      }
      default -> {
        return Boolean.TRUE;
      }
    }
  }

  private void markDocuments(IdentityVerification verification, DocumentValidationStatus status) {
    for (IdentityDocument d : documents.findByIdentityVerificationIdOrderByCapturedAtAsc(verification.getId())) {
      if (d.getValidationStatus() == DocumentValidationStatus.RECEIVED) {
        d.validated(status);
        documents.save(d);
      }
    }
  }

  private LocalDate today() {
    return LocalDate.ofInstant(Instant.now(clock), ZoneOffset.UTC);
  }
}
