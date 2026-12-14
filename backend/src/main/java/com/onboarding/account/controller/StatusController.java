package com.onboarding.account.controller;

import com.onboarding.account.dto.status.ApplicationStatusResponse;
import com.onboarding.account.dto.status.ScreeningEvidenceResponse;
import com.onboarding.account.security.CurrentUser;
import com.onboarding.account.service.ScreeningService;
import com.onboarding.account.service.StatusService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import java.util.UUID;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

/** FR-004 reads. There is no endpoint that starts or changes screening. Mounted under {@code /api/v1}. */
@RestController
public class StatusController {

  private final StatusService status;
  private final ScreeningService screening;

  public StatusController(StatusService status, ScreeningService screening) {
    this.status = status;
    this.screening = screening;
  }

  @Operation(operationId = "getApplicationStatus")
  @GetMapping("/applications/{applicationId}/status")
  public ApplicationStatusResponse getApplicationStatus(@PathVariable UUID applicationId,
      @Parameter(hidden = true) CurrentUser user) {
    return status.getStatus(applicationId, user);
  }

  @Operation(operationId = "getScreeningEvidence")
  @GetMapping("/applications/{applicationId}/screening")
  public ScreeningEvidenceResponse getScreeningEvidence(@PathVariable UUID applicationId,
      @Parameter(hidden = true) CurrentUser user) {
    return screening.evidence(applicationId, user);
  }
}
