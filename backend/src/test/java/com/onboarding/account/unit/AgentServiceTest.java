package com.onboarding.account.unit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.onboarding.account.dto.agent.AgentRunResponse;
import com.onboarding.account.dto.agent.RunAdvisoryAgentRequest;
import com.onboarding.account.dto.event.ApplicationEventResponse;
import com.onboarding.account.dto.event.RecordEventCommand;
import com.onboarding.account.exception.DependencyUnavailableException;
import com.onboarding.account.exception.ForbiddenException;
import com.onboarding.account.exception.ValidationException;
import com.onboarding.account.model.ActorType;
import com.onboarding.account.model.AgentRun;
import com.onboarding.account.model.AgentRunStatus;
import com.onboarding.account.model.AgentType;
import com.onboarding.account.model.EventName;
import com.onboarding.account.repository.AgentRunRepository;
import com.onboarding.account.repository.ReferralCaseRepository;
import com.onboarding.account.security.CurrentUser;
import com.onboarding.account.service.AdvisoryAgent;
import com.onboarding.account.service.AgentService;
import com.onboarding.account.service.ApplicationAccess;
import com.onboarding.account.service.ApplicationEventService;
import com.onboarding.account.service.AuditService;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.SimpleTransactionStatus;

class AgentServiceTest {

  private final UUID applicationId = UUID.randomUUID();
  private final UUID analystId = UUID.randomUUID();
  private final CurrentUser analyst = new CurrentUser(analystId, UUID.randomUUID(), "a", "ANALYST", analystId,
      Set.of("ONBOARDING_ANALYST"));
  private AgentRunRepository runs;
  private ApplicationEventService events;
  private ApplicationAccess access;
  private AdvisoryAgent triage;
  private AgentService service;

  @BeforeEach
  void setUp() {
    runs = mock(AgentRunRepository.class);
    events = mock(ApplicationEventService.class);
    access = mock(ApplicationAccess.class);
    when(runs.saveAndFlush(any(AgentRun.class))).thenAnswer(i -> i.getArgument(0));
    when(events.record(any())).thenReturn(new ApplicationEventResponse(7L, applicationId, "AgentOutput", Instant.now(),
        "AGENT", null, "c", null, null, null, null, null, null));
    triage = mock(AdvisoryAgent.class);
    when(triage.type()).thenReturn(AgentType.SCREENING_TRIAGE);
    AdvisoryAgent help = mock(AdvisoryAgent.class);
    when(help.type()).thenReturn(AgentType.CUSTOMER_HELP);
    when(help.run(any())).thenReturn(new AdvisoryAgent.Output("Help text", "application:APP-1", "application:x"));
    PlatformTransactionManager tm = mock(PlatformTransactionManager.class);
    when(tm.getTransaction(any())).thenReturn(new SimpleTransactionStatus());
    service = new AgentService(access, mock(ReferralCaseRepository.class), runs, events, mock(AuditService.class),
        List.of(triage, help), Clock.fixed(Instant.parse("2026-01-10T09:00:00Z"), ZoneOffset.UTC), tm);
  }

  @Test
  void aCompletedRunStoresInputsSourceAndTimeAndWritesAnAgentOutputEvent() {
    when(triage.run(any())).thenReturn(new AdvisoryAgent.Output("All clear", "screening_result:run-1", "application:x"));
    AgentRunResponse out = service.run(applicationId, new RunAdvisoryAgentRequest(AgentType.SCREENING_TRIAGE, null, null),
        analyst);
    assertThat(out.advisoryOnly()).isTrue();
    assertThat(out.runStatus()).isEqualTo(AgentRunStatus.COMPLETED);
    assertThat(out.citedSource()).isEqualTo("screening_result:run-1");
    assertThat(out.startedAt()).isNotNull();
    assertThat(out.applicationEventId()).isEqualTo(7L);
    ArgumentCaptor<RecordEventCommand> event = ArgumentCaptor.forClass(RecordEventCommand.class);
    verify(events).record(event.capture());
    assertThat(event.getValue().eventName()).isEqualTo(EventName.AGENT_OUTPUT);
    assertThat(event.getValue().actorType()).isEqualTo(ActorType.AGENT);
    assertThat(event.getValue().citedSource()).isEqualTo("screening_result:run-1");
  }

  @Test
  void aFailingAgentIsRecordedFailedAndAnswers503() {
    when(triage.run(any())).thenThrow(new IllegalStateException("boom"));
    assertThatThrownBy(() -> service.run(applicationId,
        new RunAdvisoryAgentRequest(AgentType.SCREENING_TRIAGE, null, null), analyst))
        .isInstanceOf(DependencyUnavailableException.class);
    ArgumentCaptor<AgentRun> saved = ArgumentCaptor.forClass(AgentRun.class);
    verify(runs).saveAndFlush(saved.capture());
    assertThat(saved.getValue().getRunStatus()).isEqualTo(AgentRunStatus.FAILED);
  }

  @Test
  void aReferralSummaryNeedsACaseId() {
    AdvisoryAgent summary = mock(AdvisoryAgent.class);
    when(summary.type()).thenReturn(AgentType.REFERRAL_SUMMARY);
    PlatformTransactionManager tm = mock(PlatformTransactionManager.class);
    when(tm.getTransaction(any())).thenReturn(new SimpleTransactionStatus());
    AgentService withSummary = new AgentService(access, mock(ReferralCaseRepository.class), runs, events,
        mock(AuditService.class), List.of(summary), Clock.systemUTC(), tm);
    assertThatThrownBy(() -> withSummary.run(applicationId,
        new RunAdvisoryAgentRequest(AgentType.REFERRAL_SUMMARY, null, null), analyst))
        .isInstanceOf(ValidationException.class);
  }

  @Test
  void anApplicantCannotRunAnAnalystAgent() {
    when(access.analyst(any())).thenThrow(new ForbiddenException("no"));
    CurrentUser applicant = new CurrentUser(UUID.randomUUID(), UUID.randomUUID(), "x", "APPLICANT", UUID.randomUUID(),
        Set.of("APPLICANT"));
    assertThatThrownBy(() -> service.run(applicationId,
        new RunAdvisoryAgentRequest(AgentType.SCREENING_TRIAGE, null, null), applicant))
        .isInstanceOf(ForbiddenException.class);
  }
}
