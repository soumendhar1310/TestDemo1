package com.onboarding.account.controller;

import com.onboarding.account.dto.agent.AgentRunResponse;
import com.onboarding.account.dto.agent.RunAdvisoryAgentRequest;
import com.onboarding.account.security.CurrentUser;
import com.onboarding.account.service.AgentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Advisory agent output for a person to read. Text only. */
@RestController
public class AgentController {

  private final AgentService agents;

  public AgentController(AgentService agents) {
    this.agents = agents;
  }

  @Operation(operationId = "runAdvisoryAgent")
  @PostMapping("/applications/{applicationId}/agent-runs")
  @ResponseStatus(HttpStatus.CREATED)
  public AgentRunResponse run(@PathVariable UUID applicationId, @Parameter(hidden = true) CurrentUser user,
      @Valid @RequestBody RunAdvisoryAgentRequest request) {
    return agents.run(applicationId, request, user);
  }
}
