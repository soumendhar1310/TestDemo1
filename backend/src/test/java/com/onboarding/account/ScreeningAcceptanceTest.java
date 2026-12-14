package com.onboarding.account;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import com.onboarding.account.model.LifecycleState;
import com.onboarding.account.repository.ApplicationRepository;
import com.onboarding.account.service.WorkItemRunner;
import com.onboarding.account.support.ApiSupport;
import com.onboarding.account.support.AuthTestSupport;
import com.onboarding.account.support.IdentityFlow;
import com.onboarding.account.support.IntegrationTest;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpMethod;
import org.springframework.jdbc.core.JdbcTemplate;

@IntegrationTest
class ScreeningAcceptanceTest {

  @Autowired TestRestTemplate http;
  @Autowired WorkItemRunner runner;
  @Autowired ApplicationRepository applications;
  @Autowired JdbcTemplate jdbc;

  private ApiSupport.Registered run(String prefix, LifecycleState target) {
    ApiSupport.Registered r = IdentityFlow.detailsCaptured(http, prefix);
    IdentityFlow.startCheck(http, r);
    IdentityFlow.runUntil(runner, applications, r.applicationId(), target);
    return r;
  }

  private JsonNode evidence(ApiSupport.Registered r) {
    String analyst = AuthTestSupport.login(http, AuthTestSupport.analyst());
    return ApiSupport.get(http, "/api/v1/applications/" + r.applicationId() + "/screening", analyst).getBody();
  }

  private UUID applicationOf(String email) {
    return IdentityFlow.uuid(jdbc.queryForObject("select a.id from application a join applicant p "
        + "on p.id = a.applicant_id where p.email = ?", byte[].class, email));
  }

  private List<String> events(ApiSupport.Registered r) {
    return jdbc.queryForList("select event_name from application_event where application_id = ? order by id",
        String.class, IdentityFlow.id(r.applicationId()));
  }

  @Test
  void aCleanApplicantIsApprovedAndAnalystsSeeThreeClearResultsAndLowRisk() {
    ApiSupport.Registered r = run("clean.", LifecycleState.APPROVED);
    JsonNode e = evidence(r);
    assertThat(e.get("results")).hasSize(3);
    e.get("results").forEach(x -> assertThat(x.get("matchOutcome").asText()).isEqualTo("CLEAR"));
    assertThat(e.get("risk").get("riskRating").asText()).isEqualTo("LOW");
    assertThat(e.get("screeningCompletedAt").isNull()).isFalse();
    assertThat(events(r)).containsSubsequence("IdentityVerified", "ScreeningCompleted");
    assertThat(jdbc.queryForObject("select count(*) from referral_case where application_id = ?", Integer.class,
        IdentityFlow.id(r.applicationId()))).isZero();
  }

  @Test
  void aPepMatchRaisesAReferralWithATargetDateAndCannotBeApproved() {
    ApiSupport.Registered r = run("pep.", LifecycleState.MANUAL_REVIEW);
    JsonNode e = evidence(r);
    assertThat(e.get("results").toString()).contains("\"PEP\"").contains("\"MATCH\"");
    Instant target = Instant.ofEpochMilli(jdbc.queryForObject(
        "select decision_target_at from referral_case where application_id = ? and trigger_type = 'PEP'",
        Long.class, IdentityFlow.id(r.applicationId())));
    assertThat(Duration.between(Instant.now(), target).toHours()).isBetween(70L, 72L);
    JsonNode status = IdentityFlow.status(http, r);
    assertThat(status.get("referralOpen").asBoolean()).isTrue();
    assertThat(status.get("replyBy").isNull()).isFalse();
    assertThat(status.get("checksProgress").asText()).isEqualTo("NEEDS_REVIEW");
    assertThat(status.toString()).doesNotContain("PEP").doesNotContain("MATCH").doesNotContain("HIGH")
        .doesNotContain("riskRating");
    assertThat(events(r)).contains("ReferralRaised");
  }

  @Test
  void aHighRiskRatingRaisesAReferralAndCannotBeApproved() {
    ApiSupport.Registered r = run("highrisk.", LifecycleState.MANUAL_REVIEW);
    assertThat(evidence(r).get("risk").get("riskRating").asText()).isEqualTo("HIGH");
    assertThat(jdbc.queryForObject("select trigger_type from referral_case where application_id = ?", String.class,
        IdentityFlow.id(r.applicationId()))).isEqualTo("HIGH_RISK");
  }

  @Test
  void aFailedIdentityRaisesAFailedIdentityReferralBeforeScreeningStarts() {
    ApiSupport.Registered r = run("idfail.", LifecycleState.MANUAL_REVIEW);
    assertThat(jdbc.queryForObject("select trigger_type from referral_case where application_id = ?", String.class,
        IdentityFlow.id(r.applicationId()))).isEqualTo("FAILED_IDENTITY");
    assertThat(events(r)).containsSubsequence("IdentityFailed", "ReferralRaised");
    assertThat(evidence(r).get("results")).isEmpty();
    assertThat(jdbc.queryForObject("select count(*) from work_item where application_id = ? and work_type = 'CASE_SYNC'",
        Integer.class, IdentityFlow.id(r.applicationId()))).isEqualTo(1);
  }

  @Test
  void screeningEvidenceIsAnalystOnly() {
    ApiSupport.Registered r = run("clean.", LifecycleState.APPROVED);
    assertThat(ApiSupport.get(http, "/api/v1/applications/" + r.applicationId() + "/screening", r.token())
        .getStatusCode().value()).isEqualTo(403);
    assertThat(ApiSupport.get(http, "/api/v1/applications/" + r.applicationId() + "/screening", null)
        .getStatusCode().value()).isEqualTo(401);
  }

  @Test
  void thereIsNoEndpointToStartOrChangeScreening() {
    ApiSupport.Registered r = run("clean.", LifecycleState.APPROVED);
    String analyst = AuthTestSupport.login(http, AuthTestSupport.analyst());
    for (HttpMethod method : List.of(HttpMethod.POST, HttpMethod.PUT, HttpMethod.DELETE)) {
      assertThat(ApiSupport.call(http, method, "/api/v1/applications/" + r.applicationId() + "/screening", analyst,
          ApiSupport.key(), java.util.Map.of()).getStatusCode().value()).isIn(404, 405);
    }
  }

  @Test
  void seededPersonasShowTheirScreens() {
    String elena = AuthTestSupport.login(http, AuthTestSupport.applicant("elena.rossi"));
    String analyst = AuthTestSupport.login(http, AuthTestSupport.analyst());
    UUID id = applicationOf("elena.rossi@demo.local");
    JsonNode status = ApiSupport.get(http, "/api/v1/applications/" + id + "/status", elena).getBody();
    assertThat(status.get("lifecycleState").asText()).isEqualTo("MANUAL_REVIEW");
    assertThat(status.get("identityProgress").asText()).isEqualTo("NEEDS_REVIEW");
    assertThat(status.get("replyBy").isNull()).isFalse();
    JsonNode evidence = ApiSupport.get(http, "/api/v1/applications/" + id + "/screening", analyst).getBody();
    assertThat(evidence.get("risk").get("riskRating").asText()).isEqualTo("MEDIUM");
    assertThat(jdbc.queryForObject("select case_reference from referral_case where application_id = ?", String.class,
        IdentityFlow.id(id))).isEqualTo("RC-1051");
    assertThat(jdbc.queryForObject("select count(*) from referral_case_assignment a join referral_case c "
        + "on c.id = a.referral_case_id where c.case_reference in ('RC-1051','RC-1042') and a.active_marker = 'ACTIVE'",
        Integer.class)).isEqualTo(2);
    assertThat(jdbc.queryForObject("select count(*) from referral_case where case_reference in "
        + "('RC-1057','RC-1060') and not exists (select 1 from referral_case_assignment x where "
        + "x.referral_case_id = referral_case.id)", Integer.class)).isEqualTo(2);
  }

  @Test
  void devPatelStaysInProgressAndErinsChecksAreDelayed() {
    String dev = AuthTestSupport.login(http, AuthTestSupport.applicant("dev.patel"));
    UUID devId = applicationOf("dev.patel@demo.local");
    JsonNode devStatus = ApiSupport.get(http, "/api/v1/applications/" + devId + "/status", dev).getBody();
    assertThat(devStatus.get("lifecycleState").asText()).isEqualTo("SCREENING");
    assertThat(devStatus.get("identityProgress").asText()).isEqualTo("COMPLETED");
    assertThat(devStatus.get("checksProgress").asText()).isEqualTo("IN_PROGRESS");
    assertThat(devStatus.get("checksDelayed").asBoolean()).isFalse();

    String erin = AuthTestSupport.login(http, AuthTestSupport.applicant("unavail.erin.walsh"));
    UUID erinId = applicationOf("unavail.erin.walsh@demo.local");
    IdentityFlow.until(() -> {
      runner.runDueNow();
      return "RETRY_WAIT".equals(jdbc.queryForObject(
          "select work_status from work_item where application_id = ? and work_type = 'SCREENING_RUN'",
          String.class, IdentityFlow.id(erinId)));
    });
    JsonNode erinStatus = ApiSupport.get(http, "/api/v1/applications/" + erinId + "/status", erin).getBody();
    assertThat(erinStatus.get("lifecycleState").asText()).isEqualTo("SCREENING");
    assertThat(erinStatus.get("checksDelayed").asBoolean()).isTrue();
  }
}
