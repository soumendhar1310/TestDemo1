package com.onboarding.account.dto.event;

import com.onboarding.account.model.ActorType;
import com.onboarding.account.model.AgentType;
import com.onboarding.account.model.EventName;
import java.util.UUID;

/** Input for {@code ApplicationEventService.record}. Optional fields may be null. */
public record RecordEventCommand(
    UUID applicationId, EventName eventName, ActorType actorType, String actorId, String causationReference,
    String inputSummary, String citedSource, AgentType agentType, UUID agentRunId, String payloadReference) {

  public static RecordEventCommand of(UUID applicationId, EventName name, ActorType actorType, String actorId) {
    return new RecordEventCommand(applicationId, name, actorType, actorId, null, null, null, null, null, null);
  }
}
