package com.onboarding.account.controller;

import com.onboarding.account.dto.terms.AcceptTermsRequest;
import com.onboarding.account.dto.terms.ConsentOutcome;
import com.onboarding.account.dto.terms.ConsentRecordResponse;
import com.onboarding.account.dto.terms.CurrentTermsResponse;
import com.onboarding.account.security.CurrentUser;
import com.onboarding.account.service.ConsentService;
import com.onboarding.account.service.TermsService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Size;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

/** FR-006 terms and consent. */
@RestController
public class TermsController {

  private final TermsService terms;
  private final ConsentService consents;

  public TermsController(TermsService terms, ConsentService consents) {
    this.terms = terms;
    this.consents = consents;
  }

  @Operation(operationId = "getCurrentTerms")
  @GetMapping("/products/{productId}/current-terms")
  public CurrentTermsResponse currentTerms(@PathVariable UUID productId, @Parameter(hidden = true) CurrentUser user) {
    return terms.currentTerms(productId, user);
  }

  @Operation(operationId = "acceptTerms")
  @PostMapping("/applications/{applicationId}/consents")
  public ResponseEntity<ConsentRecordResponse> acceptTerms(@PathVariable UUID applicationId,
      @Parameter(hidden = true) CurrentUser user,
      @RequestHeader("Idempotency-Key") @Size(min = 8, max = 100) String idempotencyKey,
      @Valid @RequestBody AcceptTermsRequest request) {
    ConsentOutcome outcome = consents.acceptTerms(applicationId, user, idempotencyKey, request);
    ResponseEntity.BodyBuilder builder = ResponseEntity.status(outcome.replayed() ? HttpStatus.OK : HttpStatus.CREATED);
    if (outcome.replayed()) {
      builder.header(ApplicationController.REPLAYED, "true");
    }
    return builder.body(outcome.body());
  }
}
