package com.onboarding.account.service;

import com.onboarding.account.adapter.EventStreamingPort;
import com.onboarding.account.dto.event.ApplicationEventResponse;
import com.onboarding.account.dto.work.WorkClaim;
import com.onboarding.account.model.WorkType;
import org.springframework.stereotype.Component;

/** Sends a persisted ApplicationEvent to the event streaming platform (after commit, with retry). */
@Component
public class EventPublishHandler implements WorkItemHandler {

  private final ApplicationEventService events;
  private final EventStreamingPort streaming;

  public EventPublishHandler(ApplicationEventService events, EventStreamingPort streaming) {
    this.events = events;
    this.streaming = streaming;
  }

  @Override
  public WorkType workType() {
    return WorkType.EVENT_PUBLISH;
  }

  @Override
  public void handle(WorkClaim claim) {
    if (claim.applicationEventId() == null) {
      throw new IllegalStateException("EVENT_PUBLISH work item without an event reference");
    }
    ApplicationEventResponse event = events.get(claim.applicationEventId());
    streaming.publish(event);
  }
}
