package com.onboarding.account.unit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.onboarding.account.dto.account.GateResultResponse;
import com.onboarding.account.exception.ApiException;
import com.onboarding.account.exception.GateFailedException;
import com.onboarding.account.model.GateCode;
import com.onboarding.account.model.ReferralCase;
import com.onboarding.account.model.ReferralTrigger;
import com.onboarding.account.model.SupportNeedCategory;
import com.onboarding.account.model.VulnerabilityMarker;
import com.onboarding.account.model.VulnerabilityReview;
import com.onboarding.account.model.ReviewOutcome;
import com.onboarding.account.repository.ReferralCaseRepository;
import com.onboarding.account.repository.VulnerabilityMarkerRepository;
import com.onboarding.account.repository.VulnerabilityReviewRepository;
import com.onboarding.account.service.GateEvaluator;
import com.onboarding.account.service.LifecycleGateService;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class LifecycleGateServiceTest {

  private final UUID applicationId = UUID.randomUUID();
  private GateEvaluator evaluator;
  private VulnerabilityMarkerRepository markers;
  private VulnerabilityReviewRepository reviews;
  private ReferralCaseRepository cases;
  private LifecycleGateService service;
  private ReferralCase referral;

  @BeforeEach
  void setUp() {
    evaluator = mock(GateEvaluator.class);
    markers = mock(VulnerabilityMarkerRepository.class);
    reviews = mock(VulnerabilityReviewRepository.class);
    cases = mock(ReferralCaseRepository.class);
    referral = new ReferralCase(UUID.randomUUID(), "RC-1", applicationId, ReferralTrigger.VULNERABILITY_REVIEW,
        Instant.now(), "c", "t");
    when(cases.findById(referral.getId())).thenReturn(Optional.of(referral));
    service = new LifecycleGateService(evaluator, markers, reviews, cases);
  }

  private static GateResultResponse gate(GateCode code, boolean passed) {
    return new GateResultResponse(code, passed, passed ? null : "no");
  }

  @Test
  void openingNamesEveryFailingGateInOrder() {
    when(evaluator.evaluate(applicationId)).thenReturn(List.of(gate(GateCode.IDENTITY_PASSED, false),
        gate(GateCode.SANCTIONS_PASSED, true), gate(GateCode.CURRENT_TERMS_ACCEPTED, false)));
    assertThatThrownBy(() -> service.assertOpeningAllowed(applicationId)).isInstanceOfSatisfying(
        GateFailedException.class, e -> assertThat(e.getFailingGates())
            .containsExactly("IDENTITY_PASSED", "CURRENT_TERMS_ACCEPTED"));
  }

  @Test
  void approvalNeedsIdentityAndSanctionsOnly() {
    when(evaluator.evaluate(eq(GateCode.IDENTITY_PASSED), any(UUID.class))).thenReturn(gate(GateCode.IDENTITY_PASSED, true));
    when(evaluator.evaluate(eq(GateCode.SANCTIONS_PASSED), any(UUID.class))).thenReturn(gate(GateCode.SANCTIONS_PASSED, false));
    assertThatThrownBy(() -> service.assertApprovalAllowed(applicationId)).isInstanceOfSatisfying(
        GateFailedException.class, e -> assertThat(e.getFailingGates()).containsExactly("SANCTIONS_PASSED"));
  }

  @Test
  void aDeclineWithoutAConsentedMarkerNeedsNoReview() {
    when(markers.findByApplicationIdAndRevokedAtIsNullOrderBySupportNeedCategoryAsc(applicationId)).thenReturn(List.of());
    assertThatCode(() -> service.assertDeclineAllowed(referral.getId(), null)).doesNotThrowAnyException();
  }

  @Test
  void aDeclineWithAConsentedMarkerNeedsAReviewOnThisCase() {
    VulnerabilityMarker marker = new VulnerabilityMarker(UUID.randomUUID(), UUID.randomUUID(), applicationId,
        SupportNeedCategory.LARGE_PRINT, "n", Instant.now());
    when(markers.findByApplicationIdAndRevokedAtIsNullOrderBySupportNeedCategoryAsc(applicationId))
        .thenReturn(List.of(marker));
    when(reviews.findByReferralCaseIdOrderByReviewedAtAsc(referral.getId())).thenReturn(List.of());
    assertThatThrownBy(() -> service.assertDeclineAllowed(referral.getId(), null)).isInstanceOfSatisfying(
        ApiException.class, e -> assertThat(e.getCode()).isEqualTo("VULNERABILITY_REVIEW_REQUIRED"));
    VulnerabilityReview review = new VulnerabilityReview(UUID.randomUUID(), marker.getId(), applicationId,
        referral.getId(), UUID.randomUUID(), Instant.now(), ReviewOutcome.NO_BARRIER_TO_DECISION, null);
    when(reviews.findByReferralCaseIdOrderByReviewedAtAsc(referral.getId())).thenReturn(List.of(review));
    assertThatCode(() -> service.assertDeclineAllowed(referral.getId(), review.getId())).doesNotThrowAnyException();
  }
}
