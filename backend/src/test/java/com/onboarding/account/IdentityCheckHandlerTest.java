package com.onboarding.account;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.onboarding.account.dto.work.WorkClaim;
import com.onboarding.account.exception.DependencyUnavailableException;
import com.onboarding.account.exception.PolicyNotConfiguredException;
import com.onboarding.account.model.LifecycleState;
import com.onboarding.account.model.WorkType;
import com.onboarding.account.repository.ApplicationRepository;
import com.onboarding.account.service.IdentityCheckHandler;
import com.onboarding.account.support.ApiSupport;
import com.onboarding.account.support.IdentityFlow;
import com.onboarding.account.support.IntegrationTest;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.jdbc.core.JdbcTemplate;

@IntegrationTest
class IdentityCheckHandlerTest {

  @Autowired TestRestTemplate http;
  @Autowired IdentityCheckHandler handler;
  @Autowired ApplicationRepository applications;
  @Autowired JdbcTemplate jdbc;

  private ApiSupport.Registered started(String prefix) {
    ApiSupport.Registered r = IdentityFlow.detailsCaptured(http, prefix);
    assertThat(IdentityFlow.startCheck(http, r).getStatusCode().value()).isEqualTo(202);
    return r;
  }

  private WorkClaim claim(ApiSupport.Registered r) {
    return new WorkClaim(UUID.randomUUID(), WorkType.IDENTITY_CHECK, r.applicationId(), null, null, 1, 5, null, "t");
  }

  private LifecycleState state(ApiSupport.Registered r) {
    return applications.findById(r.applicationId()).orElseThrow().getLifecycleState();
  }

  private List<String> events(ApiSupport.Registered r) {
    return jdbc.queryForList("select event_name from application_event where application_id = ? order by id",
        String.class, IdentityFlow.id(r.applicationId()));
  }

  private String workStatus(ApiSupport.Registered r, String type) {
    return jdbc.queryForObject("select count(*) from work_item where application_id = ? and work_type = ?",
        String.class, IdentityFlow.id(r.applicationId()), type);
  }

  @Test
  void passedMovesToScreeningQueuesTheScreeningRunAndRecordsIdentityVerified() {
    ApiSupport.Registered r = started("plain.");
    handler.handle(claim(r));
    // The after-commit event bus may already have run the queued screening, so SCREENING or later is correct.
    assertThat(state(r)).isIn(LifecycleState.SCREENING, LifecycleState.APPROVED, LifecycleState.MANUAL_REVIEW);
    assertThat(workStatus(r, "SCREENING_RUN")).isEqualTo("1");
    assertThat(events(r)).contains("IdentityVerified");
    assertThat(jdbc.queryForObject("select verified_at is not null from identity_verification where "
        + "application_id = ?", Boolean.class, IdentityFlow.id(r.applicationId()))).isTrue();
  }

  @Test
  void failedRaisesAFailedIdentityReferralWithATargetAndQueuesCaseSync() {
    ApiSupport.Registered r = started("idfail.");
    handler.handle(claim(r));
    assertThat(state(r)).isEqualTo(LifecycleState.MANUAL_REVIEW);
    assertThat(events(r)).containsSubsequence("IdentityFailed", "ReferralRaised");
    assertThat(workStatus(r, "CASE_SYNC")).isEqualTo("1");
    assertThat(jdbc.queryForObject("select decision_target_at is not null from referral_case where "
        + "application_id = ? and trigger_type = 'FAILED_IDENTITY'", Boolean.class, IdentityFlow.id(r.applicationId())))
        .isTrue();
    assertThat(jdbc.queryForObject("select verified_at is null from identity_verification where application_id = ?",
        Boolean.class, IdentityFlow.id(r.applicationId()))).isTrue();
  }

  @Test
  void unavailableStaysIdentityPendingAndThrowsSoTheItemRetries() {
    ApiSupport.Registered r = started("unavail.");
    assertThatThrownBy(() -> handler.handle(claim(r))).isInstanceOf(DependencyUnavailableException.class);
    assertThat(state(r)).isEqualTo(LifecycleState.IDENTITY_PENDING);
    assertThat(jdbc.queryForObject("select verification_result from identity_verification where application_id = ?",
        String.class, IdentityFlow.id(r.applicationId()))).isEqualTo("UNAVAILABLE");
    assertThat(workStatus(r, "SCREENING_RUN")).isEqualTo("0");
  }

  @Test
  void aRepeatAfterAnOutcomeChangesNothing() {
    ApiSupport.Registered r = started("plain.");
    handler.handle(claim(r));
    handler.handle(claim(r));
    assertThat(events(r).stream().filter("IdentityVerified"::equals).count()).isEqualTo(1);
    assertThat(workStatus(r, "SCREENING_RUN")).isEqualTo("1");
  }

  @Test
  void aFailedCheckWithNoTargetHoursPolicyChangesNothingAndLeavesTheStateAlone() {
    ApiSupport.Registered r = started("idfail.");
    String original = jdbc.queryForObject(
        "select approval_status || '|' || coalesce(value_text, '') from policy_setting where policy_key = "
            + "'referral.decision_target.hours'", String.class);
    jdbc.update("update policy_setting set approval_status = 'PENDING_APPROVAL', value_text = null "
        + "where policy_key = 'referral.decision_target.hours'");
    try {
      assertThatThrownBy(() -> handler.handle(claim(r))).isInstanceOf(PolicyNotConfiguredException.class);
      assertThat(state(r)).isEqualTo(LifecycleState.IDENTITY_PENDING);
      assertThat(jdbc.queryForObject("select count(*) from referral_case where application_id = ?", Integer.class,
          IdentityFlow.id(r.applicationId()))).isZero();
      assertThat(jdbc.queryForObject("select verification_result from identity_verification where "
          + "application_id = ?", String.class, IdentityFlow.id(r.applicationId()))).isEqualTo("PENDING");
    } finally {
      String[] parts = original.split("\\|", 2);
      jdbc.update("update policy_setting set approval_status = ?, value_text = ? where policy_key = "
          + "'referral.decision_target.hours'", parts[0], parts[1].isEmpty() ? null : parts[1]);
    }
  }
}
