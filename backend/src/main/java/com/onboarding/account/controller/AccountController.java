package com.onboarding.account.controller;

import com.onboarding.account.dto.account.AccountResponse;
import com.onboarding.account.dto.account.OpeningReadinessResponse;
import com.onboarding.account.dto.account.RequestAccountOpeningRequest;
import com.onboarding.account.dto.identity.ReceiptOutcome;
import com.onboarding.account.dto.identity.WorkItemReceipt;
import com.onboarding.account.security.CurrentUser;
import com.onboarding.account.service.AccountService;
import com.onboarding.account.service.OpeningService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Size;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

/** FR-006 opening readiness, account opening and the opened account (identifiers masked). */
@RestController
public class AccountController {

  private final OpeningService opening;
  private final AccountService accounts;

  public AccountController(OpeningService opening, AccountService accounts) {
    this.opening = opening;
    this.accounts = accounts;
  }

  @Operation(operationId = "getOpeningReadiness")
  @GetMapping("/applications/{applicationId}/opening-readiness")
  public OpeningReadinessResponse readiness(@PathVariable UUID applicationId,
      @Parameter(hidden = true) CurrentUser user) {
    return opening.getOpeningReadiness(applicationId, user);
  }

  @Operation(operationId = "requestAccountOpening")
  @PostMapping("/applications/{applicationId}/account-opening")
  public ResponseEntity<WorkItemReceipt> requestOpening(@PathVariable UUID applicationId,
      @Parameter(hidden = true) CurrentUser user,
      @RequestHeader("Idempotency-Key") @Size(min = 8, max = 100) String idempotencyKey,
      @Valid @RequestBody RequestAccountOpeningRequest request) {
    ReceiptOutcome outcome = opening.requestOpening(applicationId, user, idempotencyKey, request);
    ResponseEntity.BodyBuilder builder = ResponseEntity.accepted();
    if (outcome.replayed()) {
      builder.header(ApplicationController.REPLAYED, "true");
    }
    return builder.body(outcome.receipt());
  }

  @Operation(operationId = "getAccountForApplication")
  @GetMapping("/applications/{applicationId}/account")
  public AccountResponse forApplication(@PathVariable UUID applicationId, @Parameter(hidden = true) CurrentUser user) {
    return accounts.getForApplication(applicationId, user);
  }

  @Operation(operationId = "getAccount")
  @GetMapping("/accounts/{accountId}")
  public AccountResponse get(@PathVariable UUID accountId, @Parameter(hidden = true) CurrentUser user) {
    return accounts.get(accountId, user);
  }
}
