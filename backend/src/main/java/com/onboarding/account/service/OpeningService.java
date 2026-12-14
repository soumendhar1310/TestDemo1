package com.onboarding.account.service;

import com.onboarding.account.dto.account.GateResultResponse;
import com.onboarding.account.dto.account.OpeningReadinessResponse;
import com.onboarding.account.dto.account.RequestAccountOpeningRequest;
import com.onboarding.account.dto.common.IdempotencyOutcome;
import com.onboarding.account.dto.identity.ReceiptOutcome;
import com.onboarding.account.dto.work.EnqueueWorkCommand;
import com.onboarding.account.dto.work.WorkItemResponse;
import com.onboarding.account.exception.ApiException;
import com.onboarding.account.mapper.IdentityMapper;
import com.onboarding.account.model.ActorType;
import com.onboarding.account.model.Application;
import com.onboarding.account.model.AuditOutcome;
import com.onboarding.account.model.AuditSeverity;
import com.onboarding.account.model.LifecycleState;
import com.onboarding.account.model.WorkItem;
import com.onboarding.account.model.WorkType;
import com.onboarding.account.repository.WorkItemRepository;
import com.onboarding.account.security.CurrentUser;
import com.onboarding.account.util.TokenHasher;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Algorithm B. Opening only queues work, after every gate has passed; core banking is never called inline. */
@Service
public class OpeningService {

  static final String OPERATION = "requestAccountOpening";

  private final ApplicationAccess access;
  private final LifecycleGateService lifecycleGates;
  private final GateEvaluator gates;
  private final WorkItemService workItems;
  private final WorkItemRepository workItemRows;
  private final IdempotencyService idempotency;
  private final AuditService audit;

  public OpeningService(ApplicationAccess access, LifecycleGateService lifecycleGates, GateEvaluator gates,
      WorkItemService workItems, WorkItemRepository workItemRows, IdempotencyService idempotency, AuditService audit) {
    this.access = access;
    this.lifecycleGates = lifecycleGates;
    this.gates = gates;
    this.workItems = workItems;
    this.workItemRows = workItemRows;
    this.idempotency = idempotency;
    this.audit = audit;
  }

  @Transactional
  public ReceiptOutcome requestOpening(UUID applicationId, CurrentUser user, String idempotencyKey,
      RequestAccountOpeningRequest request) {
    Application application = access.owned(applicationId, user);
    String principal = "user:" + user.userId();
    IdempotencyOutcome replay = idempotency.begin(OPERATION, principal, idempotencyKey,
        TokenHasher.sha256Hex(applicationId + "|" + request.applicationVersion()), applicationId);
    if (replay.replay()) {
      WorkItem item = workItemRows.findById(UUID.fromString(replay.responseReference())).orElseThrow();
      return new ReceiptOutcome(IdentityMapper.toReceipt(item, application), true);
    }
    if (application.getLifecycleState() != LifecycleState.APPROVED) {
      throw new ApiException(409, LifecycleStateMachine.INVALID_STATE_TRANSITION,
          "The account can be opened once the application is approved");
    }
    long version = application.getVersion() == null ? 0L : application.getVersion();
    if (request.applicationVersion() != version) {
      throw new ApiException(409, "OPTIMISTIC_LOCK_CONFLICT", "The application changed; reload it and try again");
    }
    lifecycleGates.assertOpeningAllowed(applicationId);
    String key = "open-" + applicationId + "-" + TokenHasher.sha256Hex(idempotencyKey).substring(0, 24);
    WorkItemResponse queued = workItems.enqueue(new EnqueueWorkCommand(WorkType.ACCOUNT_OPEN, applicationId, null, null,
        key, idempotencyKey));
    audit.record(ActorType.APPLICANT, user.principalId().toString(), "ACCOUNT_OPENING_REQUESTED", AuditSeverity.INFO,
        "application", applicationId.toString(), AuditOutcome.SUCCESS, null);
    idempotency.complete(OPERATION, principal, idempotencyKey, 202, queued.id().toString());
    WorkItem item = workItemRows.findById(queued.id()).orElseThrow();
    return new ReceiptOutcome(IdentityMapper.toReceipt(item, application), false);
  }

  @Transactional(readOnly = true)
  public OpeningReadinessResponse getOpeningReadiness(UUID applicationId, CurrentUser user) {
    Application application = access.readable(applicationId, user);
    List<GateResultResponse> results = gates.evaluate(applicationId);
    boolean allowed = application.getLifecycleState() == LifecycleState.APPROVED
        && results.stream().allMatch(GateResultResponse::passed);
    return new OpeningReadinessResponse(applicationId, application.getLifecycleState(), results, allowed);
  }
}
