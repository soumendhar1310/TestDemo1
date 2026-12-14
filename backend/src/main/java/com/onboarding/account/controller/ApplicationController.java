package com.onboarding.account.controller;

import com.onboarding.account.dto.application.ApplicationDetailsResponse;
import com.onboarding.account.dto.application.ApplicationPageRequest;
import com.onboarding.account.dto.application.ApplicationResponse;
import com.onboarding.account.dto.application.RecordSupportNeedRequest;
import com.onboarding.account.dto.application.ResumeApplicationRequest;
import com.onboarding.account.dto.application.SaveDetailsOutcome;
import com.onboarding.account.dto.application.SaveDetailsRequest;
import com.onboarding.account.dto.application.SaveDetailsResponse;
import com.onboarding.account.dto.application.StartApplicationRequest;
import com.onboarding.account.dto.application.StartApplicationResponse;
import com.onboarding.account.dto.application.StartOutcome;
import com.onboarding.account.dto.application.SupportNeedOutcome;
import com.onboarding.account.dto.application.VulnerabilityMarkerResponse;
import com.onboarding.account.dto.common.PageResponse;
import com.onboarding.account.model.LifecycleState;
import com.onboarding.account.security.ClientAddressResolver;
import com.onboarding.account.security.CurrentUser;
import com.onboarding.account.security.OptionalUser;
import com.onboarding.account.service.ApplicationService;
import com.onboarding.account.service.EligibilityService;
import com.onboarding.account.service.SupportNeedService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Size;
import java.net.URI;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Mounted under {@code /api/v1} by {@code WebConfig}. */
@RestController
@RequestMapping("/applications")
public class ApplicationController {

  static final String REPLAYED = "Idempotency-Replayed";

  private final ApplicationService applications;
  private final EligibilityService eligibility;
  private final SupportNeedService supportNeeds;

  public ApplicationController(ApplicationService applications, EligibilityService eligibility,
      SupportNeedService supportNeeds) {
    this.applications = applications;
    this.eligibility = eligibility;
    this.supportNeeds = supportNeeds;
  }

  @Operation(operationId = "startApplication")
  @PostMapping
  @SecurityRequirements
  public ResponseEntity<StartApplicationResponse> start(@Parameter(hidden = true) @OptionalUser CurrentUser user,
      @RequestHeader("Idempotency-Key") @Size(min = 8, max = 100) String idempotencyKey,
      @Valid @RequestBody StartApplicationRequest request, HttpServletRequest http) {
    StartOutcome outcome = applications.start(user, request, idempotencyKey, ClientAddressResolver.resolve(http));
    ResponseEntity.BodyBuilder builder = outcome.created() ? ResponseEntity.status(HttpStatus.CREATED)
        : ResponseEntity.ok();
    if (outcome.created()) {
      builder.location(URI.create("/api/v1/applications/" + outcome.body().application().id()));
    }
    if (outcome.replayed()) {
      builder.header(REPLAYED, "true");
    }
    return builder.body(outcome.body());
  }

  @Operation(operationId = "resumeApplication")
  @PostMapping("/resume")
  @SecurityRequirements
  public StartApplicationResponse resume(@Valid @RequestBody ResumeApplicationRequest request,
      HttpServletRequest http) {
    return applications.resume(request.resumptionToken(), ClientAddressResolver.resolve(http));
  }

  @Operation(operationId = "listApplications")
  @GetMapping
  public PageResponse<ApplicationResponse> list(@Parameter(hidden = true) CurrentUser user,
      @RequestParam(required = false) LifecycleState lifecycleState,
      @RequestParam(required = false) List<UUID> ids, @RequestParam(required = false) Integer page,
      @RequestParam(required = false) Integer size) {
    return applications.list(user, new ApplicationPageRequest(lifecycleState, ids, page, size));
  }

  @Operation(operationId = "getApplication")
  @GetMapping("/{applicationId}")
  public ApplicationResponse get(@PathVariable UUID applicationId, @Parameter(hidden = true) CurrentUser user) {
    return applications.get(applicationId, user);
  }

  @Operation(operationId = "getApplicationDetails")
  @GetMapping("/{applicationId}/details")
  public ApplicationDetailsResponse details(@PathVariable UUID applicationId,
      @Parameter(hidden = true) CurrentUser user) {
    return eligibility.details(applicationId, user);
  }

  @Operation(operationId = "saveDetails")
  @PutMapping("/{applicationId}/details")
  public ResponseEntity<SaveDetailsResponse> saveDetails(@PathVariable UUID applicationId,
      @Parameter(hidden = true) CurrentUser user,
      @RequestHeader("Idempotency-Key") @Size(min = 8, max = 100) String idempotencyKey,
      @Valid @RequestBody SaveDetailsRequest request) {
    SaveDetailsOutcome outcome = eligibility.saveDetails(applicationId, user, request, idempotencyKey);
    ResponseEntity.BodyBuilder builder = ResponseEntity.ok();
    if (outcome.replayed()) {
      builder.header(REPLAYED, "true");
    }
    return builder.body(outcome.body());
  }

  @Operation(operationId = "recordSupportNeed")
  @PostMapping("/{applicationId}/support-needs")
  public ResponseEntity<VulnerabilityMarkerResponse> recordSupportNeed(@PathVariable UUID applicationId,
      @Parameter(hidden = true) CurrentUser user, @Valid @RequestBody RecordSupportNeedRequest request) {
    SupportNeedOutcome outcome = supportNeeds.record(applicationId, user, request);
    return ResponseEntity.status(outcome.created() ? HttpStatus.CREATED : HttpStatus.OK).body(outcome.marker());
  }
}
