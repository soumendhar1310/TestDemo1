package com.onboarding.account.service;

import com.onboarding.account.dto.agent.AgentRunResponse;
import com.onboarding.account.dto.agent.RunAdvisoryAgentRequest;
import com.onboarding.account.dto.common.FieldViolation;
import com.onboarding.account.dto.event.RecordEventCommand;
import com.onboarding.account.exception.DependencyUnavailableException;
import com.onboarding.account.exception.ValidationException;
import com.onboarding.account.model.ActorType;
import com.onboarding.account.model.AgentRun;
import com.onboarding.account.model.AgentRunStatus;
import com.onboarding.account.model.AgentType;
import com.onboarding.account.model.EventName;
import com.onboarding.account.model.ReferralCase;
import com.onboarding.account.repository.AgentRunRepository;
import com.onboarding.account.repository.ReferralCaseRepository;
import com.onboarding.account.security.CurrentUser;
import com.onboarding.account.util.CorrelationContext;
import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Runs an advisory agent for a person and records the run and an {@code AgentOutput} event together. This class has
 * no dependency on the decision, lifecycle or opening services, so no agent can approve, decline or open anything.
 */
@Service
public class AgentService {

  static final int OUTPUT_MAX = 300;

  private final ApplicationAccess access;
  private final ReferralCaseRepository cases;
  private final AgentRunRepository runs;
  private final ApplicationEventService events;
  private final AuditService audit;
  private final Map<AgentType, AdvisoryAgent> agents = new EnumMap<>(AgentType.class);
  private final Clock clock;
  private final TransactionTemplate tx;

  public AgentService(ApplicationAccess access, ReferralCaseRepository cases, AgentRunRepository runs,
      ApplicationEventService events, AuditService audit, List<AdvisoryAgent> agentList, Clock clock,
      PlatformTransactionManager transactionManager) {
    this.access = access;
    this.cases = cases;
    this.runs = runs;
    this.events = events;
    this.audit = audit;
    agentList.forEach(a -> agents.put(a.type(), a));
    this.clock = clock;
    this.tx = new TransactionTemplate(transactionManager);
  }

  public AgentRunResponse run(UUID applicationId, RunAdvisoryAgentRequest request, CurrentUser user) {
    AgentType type = request.agentType();
    UUID caseId = tx.execute(s -> authorise(applicationId, request, user));
    Instant started = now();
    AdvisoryAgent.Output output;
    try {
      output = agents.get(type).run(new AdvisoryAgent.Context(applicationId, caseId, request.question()));
    } catch (RuntimeException e) {
      tx.executeWithoutResult(s -> runs.saveAndFlush(failed(applicationId, type, started, caseId)));
      throw new DependencyUnavailableException("The assistant is unavailable");
    }
    String text = output.text().length() <= OUTPUT_MAX ? output.text() : output.text().substring(0, OUTPUT_MAX - 1) + "…";
    return tx.execute(s -> {
      AgentRun run = new AgentRun(UUID.randomUUID(), applicationId, type, AgentRunStatus.COMPLETED, started, now(),
          clip(output.inputReference()), clip(text), clip(output.citedSource()), CorrelationContext.current());
      runs.saveAndFlush(run);
      Long eventId = events.record(new RecordEventCommand(applicationId, EventName.AGENT_OUTPUT, ActorType.AGENT, null,
          null, clip(output.inputReference()), clip(output.citedSource()), type, run.getId(), null)).id();
      audit.record(user.isAnalyst() ? ActorType.ANALYST : ActorType.APPLICANT, user.principalId().toString(),
          "ADVISORY_AGENT_RUN", com.onboarding.account.model.AuditSeverity.INFO, "agent_run", run.getId().toString(),
          com.onboarding.account.model.AuditOutcome.SUCCESS, type.name());
      return new AgentRunResponse(run.getId(), applicationId, type, run.getRunStatus(), started, run.getCompletedAt(),
          run.getInputReference(), run.getCitedSource(), text, true, eventId);
    });
  }

  /** Analyst agents need the analyst role; the help agent is for the owning applicant. Returns the case id, if any. */
  private UUID authorise(UUID applicationId, RunAdvisoryAgentRequest request, CurrentUser user) {
    if (request.agentType() == AgentType.CUSTOMER_HELP) {
      access.owned(applicationId, user);
      return null;
    }
    access.analyst(user);
    access.readable(applicationId, user);
    if (request.agentType() != AgentType.REFERRAL_SUMMARY) {
      return null;
    }
    if (request.caseId() == null) {
      throw new ValidationException("caseId is required for a referral summary", List.of(
          new FieldViolation("caseId", "REQUIRED", "caseId is required for REFERRAL_SUMMARY")));
    }
    ReferralCase c = cases.findById(request.caseId()).filter(x -> x.getApplicationId().equals(applicationId))
        .orElseThrow(() -> new ValidationException("The case is not on this application", List.of(
            new FieldViolation("caseId", "INVALID", "caseId does not belong to this application"))));
    return c.getId();
  }

  private AgentRun failed(UUID applicationId, AgentType type, Instant started, UUID caseId) {
    return new AgentRun(UUID.randomUUID(), applicationId, type, AgentRunStatus.FAILED, started, now(),
        "application:" + applicationId + (caseId == null ? "" : "; case:" + caseId), null, null,
        CorrelationContext.current());
  }

  private static String clip(String value) {
    return value == null || value.length() <= 300 ? value : value.substring(0, 299) + "…";
  }

  private Instant now() {
    return Instant.now(clock).truncatedTo(ChronoUnit.MILLIS);
  }
}
