package com.onboarding.account.controller;

import com.onboarding.account.dto.common.PageResponse;
import com.onboarding.account.dto.decision.DecideOutcome;
import com.onboarding.account.dto.decision.DecideReferralRequest;
import com.onboarding.account.dto.decision.DecideReferralResponse;
import com.onboarding.account.dto.decision.DecisionResponse;
import com.onboarding.account.security.CurrentUser;
import com.onboarding.account.service.DecisionService;
import com.onboarding.account.service.StatusService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** FR-005 decisions. {@code decisionSource} is always ANALYST here. */
@RestController
public class DecisionController {

  private final DecisionService decisions;
  private final StatusService status;

  public DecisionController(DecisionService decisions, StatusService status) {
    this.decisions = decisions;
    this.status = status;
  }

  @Operation(operationId = "decideReferral")
  @PostMapping("/referrals/{caseId}/decisions")
  public ResponseEntity<DecideReferralResponse> decide(@PathVariable UUID caseId,
      @Parameter(hidden = true) CurrentUser user,
      @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
      @Valid @RequestBody DecideReferralRequest request) {
    DecideOutcome outcome = decisions.decide(caseId, request, user, idempotencyKey);
    ResponseEntity.BodyBuilder builder = ResponseEntity.status(outcome.replayed() ? HttpStatus.OK : HttpStatus.CREATED);
    if (outcome.replayed()) {
      builder.header(ApplicationController.REPLAYED, "true");
    }
    return builder.body(outcome.body());
  }

  @Operation(operationId = "listDecisions")
  @GetMapping("/decisions")
  public PageResponse<DecisionResponse> list(@Parameter(hidden = true) CurrentUser user,
      @RequestParam(required = false) UUID applicationId, @RequestParam(required = false) List<UUID> ids,
      @RequestParam(required = false) Integer page, @RequestParam(required = false) Integer size) {
    return status.listDecisions(user, applicationId, ids, page, size);
  }

  @Operation(operationId = "getDecision")
  @GetMapping("/decisions/{decisionId}")
  public DecisionResponse get(@PathVariable UUID decisionId, @Parameter(hidden = true) CurrentUser user) {
    return status.getDecision(decisionId, user);
  }
}
