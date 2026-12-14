package com.onboarding.account.controller;

import com.onboarding.account.dto.common.PageResponse;
import com.onboarding.account.dto.referral.AssignReferralRequest;
import com.onboarding.account.dto.referral.RecordVulnerabilityReviewRequest;
import com.onboarding.account.dto.referral.ReferralCaseDetailResponse;
import com.onboarding.account.dto.referral.ReferralCaseSummary;
import com.onboarding.account.dto.referral.VulnerabilityReviewResponse;
import com.onboarding.account.model.CaseStatus;
import com.onboarding.account.model.ReferralTrigger;
import com.onboarding.account.security.CurrentUser;
import com.onboarding.account.service.ReferralService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** FR-005 referral queue and case work. Analyst role only; the service enforces it. */
@RestController
public class ReferralController {

  private final ReferralService referrals;

  public ReferralController(ReferralService referrals) {
    this.referrals = referrals;
  }

  @Operation(operationId = "listReferralCases")
  @GetMapping("/referrals")
  public PageResponse<ReferralCaseSummary> list(@Parameter(hidden = true) CurrentUser user,
      @RequestParam(required = false) CaseStatus status, @RequestParam(required = false) ReferralTrigger trigger,
      @RequestParam(required = false) Boolean assignedToMe, @RequestParam(required = false) List<UUID> ids,
      @RequestParam(required = false) Integer page, @RequestParam(required = false) Integer size) {
    return referrals.list(user, status, trigger, assignedToMe, ids, page, size);
  }

  @Operation(operationId = "getReferralCase")
  @GetMapping("/referrals/{caseId}")
  public ReferralCaseDetailResponse get(@PathVariable UUID caseId, @Parameter(hidden = true) CurrentUser user) {
    return referrals.detail(caseId, user);
  }

  @Operation(operationId = "assignReferralCase")
  @PostMapping("/referrals/{caseId}/assignments")
  @ResponseStatus(HttpStatus.CREATED)
  public ReferralCaseDetailResponse assign(@PathVariable UUID caseId, @Parameter(hidden = true) CurrentUser user,
      @Valid @RequestBody AssignReferralRequest request) {
    return referrals.assign(caseId, request, user);
  }

  @Operation(operationId = "recordVulnerabilityReview")
  @PostMapping("/referrals/{caseId}/vulnerability-reviews")
  @ResponseStatus(HttpStatus.CREATED)
  public VulnerabilityReviewResponse recordReview(@PathVariable UUID caseId,
      @Parameter(hidden = true) CurrentUser user, @Valid @RequestBody RecordVulnerabilityReviewRequest request) {
    return referrals.recordVulnerabilityReview(caseId, request, user);
  }
}
