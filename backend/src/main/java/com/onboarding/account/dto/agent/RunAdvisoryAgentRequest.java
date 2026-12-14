package com.onboarding.account.dto.agent;

import com.onboarding.account.model.AgentType;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.UUID;

public record RunAdvisoryAgentRequest(
    @NotNull AgentType agentType, UUID caseId, @Size(max = 500) String question) {}
