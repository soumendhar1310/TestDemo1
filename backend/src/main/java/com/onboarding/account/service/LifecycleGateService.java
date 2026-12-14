package com.onboarding.account.service;

import com.onboarding.account.dto.account.GateResultResponse;
import com.onboarding.account.exception.ApiException;
import com.onboarding.account.exception.GateFailedException;
import com.onboarding.account.model.GateCode;
import com.onboarding.account.model.ReferralCase;
import com.onboarding.account.model.VulnerabilityMarker;
import com.onboarding.account.repository.ReferralCaseRepository;
import com.onboarding.account.repository.VulnerabilityMarkerRepository;
import com.onboarding.account.repository.VulnerabilityReviewRepository;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Refuses an opening, approval or decline when its gates are not satisfied. */
@Service
public class LifecycleGateService {

  public static final String GATE_NOT_PASSED = "GATE_NOT_PASSED";
  public static final String VULNERABILITY_REVIEW_REQUIRED = "VULNERABILITY_REVIEW_REQUIRED";

  private final GateEvaluator gates;
  private final VulnerabilityMarkerRepository markers;
  private final VulnerabilityReviewRepository reviews;
  private final ReferralCaseRepository cases;

  public LifecycleGateService(GateEvaluator gates, VulnerabilityMarkerRepository markers,
      VulnerabilityReviewRepository reviews, ReferralCaseRepository cases) {
    this.gates = gates;
    this.markers = markers;
    this.reviews = reviews;
    this.cases = cases;
  }

  /** Every opening gate must pass. */
  @Transactional(readOnly = true)
  public void assertOpeningAllowed(UUID applicationId) {
    fail(gates.evaluate(applicationId));
  }

  /** An approval needs identity PASSED and sanctions CLEAR, whoever decides. */
  @Transactional(readOnly = true)
  public void assertApprovalAllowed(UUID applicationId) {
    fail(List.of(gates.evaluate(GateCode.IDENTITY_PASSED, applicationId),
        gates.evaluate(GateCode.SANCTIONS_PASSED, applicationId)));
  }

  /** A decline with a consented marker needs a recorded review on this case. */
  @Transactional(readOnly = true)
  public void assertDeclineAllowed(UUID caseId, UUID reviewId) {
    ReferralCase referral = cases.findById(caseId).orElseThrow();
    boolean consented = markers.findByApplicationIdAndRevokedAtIsNullOrderBySupportNeedCategoryAsc(
        referral.getApplicationId()).stream().anyMatch(VulnerabilityMarker::isConsented);
    if (!consented) {
      return;
    }
    boolean reviewed = reviews.findByReferralCaseIdOrderByReviewedAtAsc(caseId).stream()
        .anyMatch(r -> reviewId == null || r.getId().equals(reviewId));
    if (!reviewed) {
      throw new ApiException(409, VULNERABILITY_REVIEW_REQUIRED,
          "A vulnerability review must be recorded on this case before a decline");
    }
  }

  private static void fail(List<GateResultResponse> results) {
    List<String> failing = results.stream().filter(r -> !r.passed()).map(r -> r.gate().name()).toList();
    if (!failing.isEmpty()) {
      throw new GateFailedException(GATE_NOT_PASSED, "One or more required checks have not passed", failing);
    }
  }
}
