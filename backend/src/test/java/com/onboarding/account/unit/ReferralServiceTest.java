package com.onboarding.account.unit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.onboarding.account.dto.work.EnqueueWorkCommand;
import com.onboarding.account.exception.PolicyNotConfiguredException;
import com.onboarding.account.model.ReferralCase;
import com.onboarding.account.model.ReferralTrigger;
import com.onboarding.account.model.WorkType;
import com.onboarding.account.repository.ApplicationRepository;
import com.onboarding.account.repository.OnboardingAnalystRepository;
import com.onboarding.account.repository.VulnerabilityMarkerRepository;
import com.onboarding.account.repository.VulnerabilityReviewRepository;
import com.onboarding.account.repository.IdentityVerificationRepository;
import com.onboarding.account.repository.ScreeningResultRepository;
import com.onboarding.account.repository.RiskAssessmentRepository;
import com.onboarding.account.repository.EligibilityAssessmentRepository;
import com.onboarding.account.repository.RulesetVersionRepository;
import com.onboarding.account.repository.OnboardingDecisionRepository;
import com.onboarding.account.service.ApplicationAccess;
import com.onboarding.account.service.AuditService;
import com.onboarding.account.service.DecisionViewAssembler;
import com.onboarding.account.service.PagingService;
import com.onboarding.account.repository.ReferralCaseAssignmentRepository;
import com.onboarding.account.repository.ReferralCaseRepository;
import com.onboarding.account.service.ApplicationEventService;
import com.onboarding.account.service.PolicyService;
import com.onboarding.account.service.ReferralService;
import com.onboarding.account.service.WorkItemService;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class ReferralServiceTest {

  private static final Instant NOW = Instant.parse("2025-06-01T10:00:00Z");

  private ReferralCaseRepository cases;
  private ApplicationEventService events;
  private WorkItemService workItems;
  private PolicyService policies;
  private ReferralService service;

  @BeforeEach
  void setUp() {
    cases = mock(ReferralCaseRepository.class);
    events = mock(ApplicationEventService.class);
    workItems = mock(WorkItemService.class);
    policies = mock(PolicyService.class);
    when(cases.saveAndFlush(any(ReferralCase.class))).thenAnswer(i -> i.getArgument(0));
    service = new ReferralService(cases, mock(ReferralCaseAssignmentRepository.class), events, workItems, policies,
        mock(ApplicationAccess.class), mock(ApplicationRepository.class), mock(OnboardingAnalystRepository.class),
        mock(VulnerabilityMarkerRepository.class), mock(VulnerabilityReviewRepository.class),
        mock(IdentityVerificationRepository.class), mock(ScreeningResultRepository.class),
        mock(RiskAssessmentRepository.class), mock(EligibilityAssessmentRepository.class),
        mock(RulesetVersionRepository.class), mock(OnboardingDecisionRepository.class),
        mock(DecisionViewAssembler.class), mock(PagingService.class), mock(AuditService.class),
        Clock.fixed(NOW, ZoneOffset.UTC));
  }

  @Test
  void decisionTargetIsNowPlusThePolicyHoursAndTheReferenceIsNextInSequence() {
    when(policies.getInt(PolicyService.REFERRAL_DECISION_TARGET_HOURS)).thenReturn(72);
    ReferralCase existing = new ReferralCase(UUID.randomUUID(), "RC-1060", UUID.randomUUID(),
        ReferralTrigger.PEP, NOW, "c", "s");
    when(cases.findByCaseReferenceStartingWith("RC-")).thenReturn(List.of(existing));

    ReferralCase raised = service.raise(UUID.randomUUID(), ReferralTrigger.PEP, "PEP match");

    assertThat(raised.getDecisionTargetAt()).isEqualTo(NOW.plus(Duration.ofHours(72)));
    assertThat(raised.getCaseReference()).isEqualTo("RC-1061");
    assertThat(raised.getOpenMarker()).isEqualTo("OPEN");
    ArgumentCaptor<EnqueueWorkCommand> work = ArgumentCaptor.forClass(EnqueueWorkCommand.class);
    verify(workItems).enqueue(work.capture());
    assertThat(work.getValue().workType()).isEqualTo(WorkType.CASE_SYNC);
    assertThat(work.getValue().referralCaseId()).isEqualTo(raised.getId());
  }

  @Test
  void firstReferenceStartsAfterTheSeededRange() {
    when(policies.getInt(PolicyService.REFERRAL_DECISION_TARGET_HOURS)).thenReturn(24);
    when(cases.findByCaseReferenceStartingWith("RC-")).thenReturn(List.of());
    assertThat(service.raise(UUID.randomUUID(), ReferralTrigger.HIGH_RISK, null).getCaseReference())
        .isEqualTo("RC-1001");
  }

  @Test
  void refusesToRaiseWhenTheTargetHoursAreNotConfigured() {
    when(policies.getInt(PolicyService.REFERRAL_DECISION_TARGET_HOURS))
        .thenThrow(new PolicyNotConfiguredException(PolicyService.REFERRAL_DECISION_TARGET_HOURS));

    assertThatThrownBy(() -> service.raise(UUID.randomUUID(), ReferralTrigger.FAILED_IDENTITY, null))
        .isInstanceOf(PolicyNotConfiguredException.class);
    verify(cases, never()).saveAndFlush(any(ReferralCase.class));
    verify(workItems, never()).enqueue(any());
  }

  @Test
  void anOpenCaseForTheSameTriggerIsReturnedNotDuplicated() {
    when(policies.getInt(PolicyService.REFERRAL_DECISION_TARGET_HOURS)).thenReturn(72);
    UUID application = UUID.randomUUID();
    ReferralCase open = new ReferralCase(UUID.randomUUID(), "RC-1042", application, ReferralTrigger.PEP, NOW, "c", "s");
    when(cases.findByApplicationIdAndTriggerTypeAndOpenMarker(application, ReferralTrigger.PEP, "OPEN"))
        .thenReturn(java.util.Optional.of(open));

    assertThat(service.raise(application, ReferralTrigger.PEP, null)).isSameAs(open);
    verify(cases, never()).saveAndFlush(any(ReferralCase.class));
  }
}
