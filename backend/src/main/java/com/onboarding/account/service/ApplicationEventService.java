package com.onboarding.account.service;

import com.onboarding.account.dto.common.FieldViolation;
import com.onboarding.account.dto.event.ApplicationEventResponse;
import com.onboarding.account.dto.event.RecordEventCommand;
import com.onboarding.account.dto.work.EnqueueWorkCommand;
import com.onboarding.account.event.AfterCommitPublisher;
import com.onboarding.account.event.ApplicationEventRecorded;
import com.onboarding.account.exception.NotFoundException;
import com.onboarding.account.exception.ValidationException;
import com.onboarding.account.mapper.ApplicationEventMapper;
import com.onboarding.account.model.ActorType;
import com.onboarding.account.model.ApplicationEvent;
import com.onboarding.account.model.EventName;
import com.onboarding.account.model.WorkType;
import com.onboarding.account.repository.ApplicationEventRepository;
import com.onboarding.account.util.CorrelationContext;
import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Records business events and queues their publication. Call inside the transaction that changed the state. */
@Service
public class ApplicationEventService {

  private final ApplicationEventRepository repository;
  private final WorkItemService workItems;
  private final AfterCommitPublisher afterCommit;
  private final Clock clock;

  public ApplicationEventService(ApplicationEventRepository repository, WorkItemService workItems,
      AfterCommitPublisher afterCommit, Clock clock) {
    this.repository = repository;
    this.workItems = workItems;
    this.afterCommit = afterCommit;
    this.clock = clock;
  }

  @Transactional
  public ApplicationEventResponse record(RecordEventCommand c) {
    validate(c);
    ApplicationEvent saved = repository.saveAndFlush(new ApplicationEvent(c.applicationId(), c.eventName(),
        Instant.now(clock).truncatedTo(ChronoUnit.MILLIS), c.actorType(), c.actorId(),
        CorrelationContext.current(), c.causationReference(), c.inputSummary(), c.citedSource(), c.agentType(),
        c.agentRunId(), c.payloadReference()));
    workItems.enqueue(new EnqueueWorkCommand(WorkType.EVENT_PUBLISH, c.applicationId(), null, saved.getId(),
        "event-" + saved.getId(), null));
    afterCommit.publish(new ApplicationEventRecorded(saved.getId(), saved.getApplicationId(),
        saved.getEventName().value()));
    return ApplicationEventMapper.toResponse(saved);
  }

  @Transactional(readOnly = true)
  public ApplicationEventResponse get(Long id) {
    return repository.findById(id).map(ApplicationEventMapper::toResponse)
        .orElseThrow(() -> new NotFoundException("Event not found"));
  }

  @Transactional(readOnly = true)
  public List<ApplicationEventResponse> listForApplication(UUID applicationId) {
    return repository.findByApplicationIdOrderByIdAsc(applicationId).stream()
        .map(ApplicationEventMapper::toResponse).toList();
  }

  /** Mirrors ck_ae_agent_fields so a violation is a 400, not a database error. */
  private static void validate(RecordEventCommand c) {
    List<FieldViolation> errors = new ArrayList<>();
    boolean agentOutput = c.eventName() == EventName.AGENT_OUTPUT;
    if (agentOutput) {
      if (c.actorType() != ActorType.AGENT) {
        errors.add(new FieldViolation("actorType", "INVALID", "AgentOutput events must have actor AGENT"));
      }
      if (c.agentType() == null) {
        errors.add(new FieldViolation("agentType", "REQUIRED", "agentType is required"));
      }
      if (c.agentRunId() == null) {
        errors.add(new FieldViolation("agentRunId", "REQUIRED", "agentRunId is required"));
      }
      if (c.inputSummary() == null) {
        errors.add(new FieldViolation("inputSummary", "REQUIRED", "inputSummary is required"));
      }
      if (c.citedSource() == null) {
        errors.add(new FieldViolation("citedSource", "REQUIRED", "citedSource is required"));
      }
    } else if (c.actorType() == ActorType.AGENT || c.agentType() != null || c.agentRunId() != null) {
      errors.add(new FieldViolation("actorType", "INVALID", "Only AgentOutput events may carry agent fields"));
    }
    if (c.actorType() == ActorType.ANONYMOUS) {
      errors.add(new FieldViolation("actorType", "INVALID", "Events need an identified actor"));
    }
    if (!errors.isEmpty()) {
      throw new ValidationException("The event is not valid", errors);
    }
  }
}
