package com.onboarding.account.controller;

import com.onboarding.account.dto.common.PageResponse;
import com.onboarding.account.dto.payee.FundingOutcome;
import com.onboarding.account.dto.payee.FundingSourceResponse;
import com.onboarding.account.dto.payee.PayeeOutcome;
import com.onboarding.account.dto.payee.PayeeResponse;
import com.onboarding.account.dto.payee.SubmitFundingRequest;
import com.onboarding.account.dto.payee.SubmitPayeeRequest;
import com.onboarding.account.dto.payee.SubmitPayeeResponse;
import com.onboarding.account.security.CurrentUser;
import com.onboarding.account.service.FundingService;
import com.onboarding.account.service.PayeeService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Size;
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

/** FR-006 payees (Confirmation of Payee before linkage) and funding. */
@RestController
public class PayeeController {

  private final PayeeService payees;
  private final FundingService funding;

  public PayeeController(PayeeService payees, FundingService funding) {
    this.payees = payees;
    this.funding = funding;
  }

  @Operation(operationId = "submitPayee")
  @PostMapping("/applications/{applicationId}/payees")
  public ResponseEntity<SubmitPayeeResponse> submitPayee(@PathVariable UUID applicationId,
      @Parameter(hidden = true) CurrentUser user,
      @RequestHeader("Idempotency-Key") @Size(min = 8, max = 100) String idempotencyKey,
      @Valid @RequestBody SubmitPayeeRequest request) {
    PayeeOutcome outcome = payees.submitPayee(applicationId, user, idempotencyKey, request);
    ResponseEntity.BodyBuilder builder = ResponseEntity.status(outcome.replayed() ? HttpStatus.OK : HttpStatus.CREATED);
    if (outcome.replayed()) {
      builder.header(ApplicationController.REPLAYED, "true");
    }
    return builder.body(outcome.body());
  }

  @Operation(operationId = "listPayees")
  @GetMapping("/applications/{applicationId}/payees")
  public PageResponse<PayeeResponse> list(@PathVariable UUID applicationId,
      @Parameter(hidden = true) CurrentUser user, @RequestParam(required = false) List<UUID> ids,
      @RequestParam(required = false) Integer page, @RequestParam(required = false) Integer size) {
    return payees.list(applicationId, ids, user, page, size);
  }

  @Operation(operationId = "submitFunding")
  @PostMapping("/applications/{applicationId}/funding")
  public ResponseEntity<FundingSourceResponse> submitFunding(@PathVariable UUID applicationId,
      @Parameter(hidden = true) CurrentUser user,
      @RequestHeader("Idempotency-Key") @Size(min = 8, max = 100) String idempotencyKey,
      @Valid @RequestBody SubmitFundingRequest request) {
    FundingOutcome outcome = funding.submitFunding(applicationId, user, idempotencyKey, request);
    ResponseEntity.BodyBuilder builder = ResponseEntity.status(outcome.replayed() ? HttpStatus.OK : HttpStatus.CREATED);
    if (outcome.replayed()) {
      builder.header(ApplicationController.REPLAYED, "true");
    }
    return builder.body(outcome.body());
  }
}
