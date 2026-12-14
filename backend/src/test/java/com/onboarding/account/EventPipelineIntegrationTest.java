package com.onboarding.account;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.onboarding.account.adapter.SandboxEventStreamingAdapter;
import com.onboarding.account.dto.event.ApplicationEventResponse;
import com.onboarding.account.dto.event.RecordEventCommand;
import com.onboarding.account.exception.ValidationException;
import com.onboarding.account.model.ActorType;
import com.onboarding.account.model.EventName;
import com.onboarding.account.model.WorkItem;
import com.onboarding.account.model.WorkStatus;
import com.onboarding.account.model.WorkType;
import com.onboarding.account.repository.ApplicantRepository;
import com.onboarding.account.repository.WorkItemRepository;
import com.onboarding.account.service.ApplicationEventService;
import com.onboarding.account.service.WorkItemRunner;
import com.onboarding.account.support.IntegrationTest;
import com.onboarding.account.support.TestData;
import java.time.Duration;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

/** Record an event, find its EVENT_PUBLISH work item, run it, and see the streaming port receive it. */
@IntegrationTest
class EventPipelineIntegrationTest {

  @Autowired ApplicationEventService events;
  @Autowired WorkItemRepository workItems;
  @Autowired WorkItemRunner runner;
  @Autowired SandboxEventStreamingAdapter streaming;
  @Autowired ApplicantRepository applicants;
  @Autowired JdbcTemplate jdbc;

  @Test
  void recordedEventIsPublishedThroughTheWorkQueue() throws Exception {
    UUID applicantId = applicants.findByEmail("amara.okafor@demo.local").orElseThrow().getId();
    UUID applicationId = TestData.insertApplication(jdbc, applicantId);

    ApplicationEventResponse recorded = events.record(
        RecordEventCommand.of(applicationId, EventName.APPLICATION_STARTED, ActorType.APPLICANT, applicantId.toString()));

    assertThat(recorded.id()).isNotNull();
    assertThat(recorded.eventName()).isEqualTo("ApplicationStarted");
    List<WorkItem> items = workItems.findByApplicationIdOrderByCreatedAtAsc(applicationId);
    assertThat(items).hasSize(1);
    assertThat(items.get(0).getWorkType()).isEqualTo(WorkType.EVENT_PUBLISH);
    assertThat(items.get(0).getApplicationEventId()).isEqualTo(recorded.id());

    long deadline = System.nanoTime() + Duration.ofSeconds(10).toNanos();
    while (System.nanoTime() < deadline
        && workItems.findById(items.get(0).getId()).orElseThrow().getWorkStatus() != WorkStatus.COMPLETED) {
      runner.runDueNow();
      Thread.sleep(50);
    }
    WorkItem done = workItems.findById(items.get(0).getId()).orElseThrow();
    assertThat(done.getWorkStatus()).isEqualTo(WorkStatus.COMPLETED);
    assertThat(done.getAttemptCount()).isGreaterThanOrEqualTo(1);
    assertThat(streaming.published()).extracting(ApplicationEventResponse::id).contains(recorded.id());
  }

  @Test
  void agentFieldsOnANonAgentEventAreRejectedBeforeTheDatabase() {
    UUID applicationId = UUID.randomUUID();
    RecordEventCommand bad = new RecordEventCommand(applicationId, EventName.ACCOUNT_OPENED, ActorType.SYSTEM, null,
        null, null, null, com.onboarding.account.model.AgentType.CUSTOMER_HELP, null, null);
    assertThatThrownBy(() -> events.record(bad)).isInstanceOf(ValidationException.class);
  }
}
