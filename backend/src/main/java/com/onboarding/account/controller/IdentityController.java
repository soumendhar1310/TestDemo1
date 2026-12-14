package com.onboarding.account.controller;

import com.onboarding.account.dto.identity.BiometricEnrollmentReferenceResponse;
import com.onboarding.account.dto.identity.FallbackDocumentResponse;
import com.onboarding.account.dto.identity.FallbackOutcome;
import com.onboarding.account.dto.identity.IdentityStatusResponse;
import com.onboarding.account.dto.identity.ReceiptOutcome;
import com.onboarding.account.dto.identity.RecordBiometricEnrolmentRequest;
import com.onboarding.account.dto.identity.SetPasscodeRequest;
import com.onboarding.account.dto.identity.SubmitFallbackDocumentRequest;
import com.onboarding.account.dto.identity.VerifyPasscodeRequest;
import com.onboarding.account.dto.identity.WorkItemReceipt;
import com.onboarding.account.security.ClientAddressResolver;
import com.onboarding.account.security.CurrentUser;
import com.onboarding.account.service.IdentityService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Size;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** FR-003. Mounted under {@code /api/v1} by {@code WebConfig}. */
@RestController
public class IdentityController {

  private final IdentityService identity;

  public IdentityController(IdentityService identity) {
    this.identity = identity;
  }

  @Operation(operationId = "setPasscode")
  @PutMapping("/auth/passcode")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void setPasscode(@Parameter(hidden = true) CurrentUser user, @Valid @RequestBody SetPasscodeRequest request) {
    identity.setPasscode(user, request.passcode());
  }

  @Operation(operationId = "verifyPasscode")
  @PostMapping("/auth/passcode/verify")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void verifyPasscode(@Parameter(hidden = true) CurrentUser user,
      @Valid @RequestBody VerifyPasscodeRequest request, HttpServletRequest http) {
    identity.verifyPasscode(user, request.passcode(), ClientAddressResolver.resolve(http));
  }

  @Operation(operationId = "recordBiometricEnrolment")
  @PutMapping("/applicants/{applicantId}/biometric-enrolment")
  public BiometricEnrollmentReferenceResponse recordBiometricEnrolment(@PathVariable UUID applicantId,
      @Parameter(hidden = true) CurrentUser user, @Valid @RequestBody RecordBiometricEnrolmentRequest request) {
    return identity.recordBiometricEnrolment(applicantId, user, request);
  }

  @Operation(operationId = "startIdentityCheck")
  @PostMapping("/applications/{applicationId}/identity-checks")
  public ResponseEntity<WorkItemReceipt> startIdentityCheck(@PathVariable UUID applicationId,
      @Parameter(hidden = true) CurrentUser user,
      @RequestHeader("Idempotency-Key") @Size(min = 8, max = 100) String idempotencyKey) {
    ReceiptOutcome outcome = identity.startCheck(applicationId, user, idempotencyKey);
    ResponseEntity.BodyBuilder builder = ResponseEntity.accepted();
    if (outcome.replayed()) {
      builder.header(ApplicationController.REPLAYED, "true");
    }
    return builder.body(outcome.receipt());
  }

  @Operation(operationId = "getIdentityStatus")
  @GetMapping("/applications/{applicationId}/identity")
  public IdentityStatusResponse getIdentityStatus(@PathVariable UUID applicationId,
      @Parameter(hidden = true) CurrentUser user) {
    return identity.getIdentityStatus(applicationId, user);
  }

  @Operation(operationId = "submitFallbackDocument")
  @PostMapping("/applications/{applicationId}/identity-documents")
  public ResponseEntity<FallbackDocumentResponse> submitFallbackDocument(@PathVariable UUID applicationId,
      @Parameter(hidden = true) CurrentUser user,
      @RequestHeader("Idempotency-Key") @Size(min = 8, max = 100) String idempotencyKey,
      @Valid @RequestBody SubmitFallbackDocumentRequest request) {
    FallbackOutcome outcome = identity.submitFallbackDocument(applicationId, user, idempotencyKey, request);
    ResponseEntity.BodyBuilder builder = ResponseEntity.accepted();
    if (outcome.replayed()) {
      builder.header(ApplicationController.REPLAYED, "true");
    }
    return builder.body(outcome.body());
  }
}
