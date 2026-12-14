package com.onboarding.account.dto.event;

import java.time.Instant;
import java.util.UUID;

public record ApplicationEventResponse(
    Long id, UUID applicationId, String eventName, Instant occurredAt, String actorType, String actorId,
    String correlationId, String causationReference, String inputSummary, String citedSource, String agentType,
    UUID agentRunId, String payloadReference) {}
