package com.onboarding.account.dto.agent;

import com.onboarding.account.model.AgentRunStatus;
import com.onboarding.account.model.AgentType;
import java.time.Instant;
import java.util.UUID;

public record AgentRunResponse(
    UUID id, UUID applicationId, AgentType agentType, AgentRunStatus runStatus, Instant startedAt,
    Instant completedAt, String inputReference, String citedSource, String outputText, boolean advisoryOnly,
    Long applicationEventId) {}
