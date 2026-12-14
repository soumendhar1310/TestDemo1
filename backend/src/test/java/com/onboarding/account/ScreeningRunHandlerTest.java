package com.onboarding.account;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.onboarding.account.dto.work.WorkClaim;
import com.onboarding.account.exception.DependencyUnavailableException;
import com.onboarding.account.model.LifecycleState;
import com.onboarding.account.model.WorkType;
import com.onboarding.account.repository.ApplicationRepository;
import com.onboarding.account.service.IdentityScreeningSeedService;
import com.onboarding.account.service.ScreeningRunHandler;
import com.onboarding.account.support.ApiSupport;
import com.onboarding.account.support.IdentityFlow;
import com.onboarding.account.support.IntegrationTest;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.jdbc.core.JdbcTemplate;

@IntegrationTest
class ScreeningRunHandlerTest {

  @Autowired TestRestTemplate http;
  @Autowired ScreeningRunHandler handler;
  @Autowired IdentityScreeningSeedService seed;
  @Autowired ApplicationRepository applications;
  @Autowired JdbcTemplate jdbc;

  private ApiSupport.Registered inScreening(String prefix) {
    ApiSupport.Registered r = IdentityFlow.detailsCaptured(http, prefix);
    assertThat(seed.seedScreening(r.applicationId(), false)).isTrue();
    return r;
  }

  private WorkClaim claim(ApiSupport.Registered r, UUID id) {
    return new WorkClaim(id, WorkType.SCREENING_RUN, r.applicationId(), null, null, 1, 5, null, "test");
  }

  private LifecycleState state(ApiSupport.Registered r) {
    return applications.findById(r.applicationId()).orElseThrow().getLifecycleState();
  }

  private int count(String table, ApiSupport.Registered r) {
    return jdbc.queryForObject("select count(*) from " + table + " where application_id = ?", Integer.class,
        IdentityFlow.id(r.applicationId()));
  }

  @Test
  void aClearNotHighApplicantGoesToApprovedWithOneResultPerType() {
    ApiSupport.Registered r = inScreening("clean.");
    handler.handle(claim(r, UUID.randomUUID()));
    assertThat(state(r)).isEqualTo(LifecycleState.APPROVED);
    assertThat(count("screening_result", r)).isEqualTo(3);
    assertThat(count("risk_assessment", r)).isEqualTo(1);
  }

  @Test
  void aRerunWithTheSameRunReferenceCreatesNoDuplicates() {
    ApiSupport.Registered r = inScreening("clean.");
    UUID item = UUID.randomUUID();
    handler.handle(claim(r, item));
    handler.handle(claim(r, item));
    assertThat(count("screening_result", r)).isEqualTo(3);
    assertThat(count("risk_assessment", r)).isEqualTo(1);
    assertThat(jdbc.queryForObject("select count(*) from application_event where application_id = ? "
        + "and event_name = 'ScreeningCompleted'", Integer.class, IdentityFlow.id(r.applicationId()))).isEqualTo(1);
  }

  @Test
  void aPepMatchIsNeverDirectlyApproved() {
    ApiSupport.Registered r = inScreening("pep.");
    handler.handle(claim(r, UUID.randomUUID()));
    assertThat(state(r)).isEqualTo(LifecycleState.MANUAL_REVIEW).isNotEqualTo(LifecycleState.APPROVED);
    assertThat(jdbc.queryForObject("select count(*) from referral_case where application_id = ? and "
        + "trigger_type = 'PEP' and open_marker = 'OPEN'", Integer.class, IdentityFlow.id(r.applicationId()))).isEqualTo(1);
  }

  @Test
  void aHighRatingIsNeverDirectlyApproved() {
    ApiSupport.Registered r = inScreening("highrisk.");
    handler.handle(claim(r, UUID.randomUUID()));
    assertThat(state(r)).isEqualTo(LifecycleState.MANUAL_REVIEW);
    assertThat(jdbc.queryForObject("select requires_edd from risk_assessment where application_id = ?",
        Boolean.class, IdentityFlow.id(r.applicationId()))).isTrue();
  }

  @Test
  void unavailableScreeningIsNotAPassKeepsTheStateAndRetries() {
    ApiSupport.Registered r = inScreening("unavail.");
    assertThatThrownBy(() -> handler.handle(claim(r, UUID.randomUUID())))
        .isInstanceOf(DependencyUnavailableException.class);
    assertThat(state(r)).isEqualTo(LifecycleState.SCREENING);
    assertThat(count("risk_assessment", r)).isZero();
    assertThat(jdbc.queryForObject("select count(*) from screening_result where application_id = ? and "
        + "match_outcome = 'UNAVAILABLE' and result_status = 'FAILED'", Integer.class, IdentityFlow.id(r.applicationId())))
        .isEqualTo(3);
  }

  @Test
  void anApplicationThatIsNotInScreeningIsLeftAlone() {
    ApiSupport.Registered r = IdentityFlow.detailsCaptured(http, "clean.");
    handler.handle(claim(r, UUID.randomUUID()));
    assertThat(state(r)).isEqualTo(LifecycleState.DETAILS_CAPTURED);
    assertThat(count("screening_result", r)).isZero();
  }
}
