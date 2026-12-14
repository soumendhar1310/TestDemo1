package com.onboarding.account.mapper;

import com.onboarding.account.dto.event.ApplicationEventResponse;
import com.onboarding.account.model.ApplicationEvent;

public final class ApplicationEventMapper {

  private ApplicationEventMapper() {}

  public static ApplicationEventResponse toResponse(ApplicationEvent e) {
    return new ApplicationEventResponse(e.getId(), e.getApplicationId(), e.getEventName().value(),
        e.getOccurredAt(), e.getActorType().name(), e.getActorId(), e.getCorrelationId(),
        e.getCausationReference(), e.getInputSummary(), e.getCitedSource(),
        e.getAgentType() == null ? null : e.getAgentType().name(), e.getAgentRunId(), e.getPayloadReference());
  }
}
