package com.onboarding.account;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import com.onboarding.account.model.LifecycleState;
import com.onboarding.account.repository.ApplicationRepository;
import com.onboarding.account.service.WorkItemRunner;
import com.onboarding.account.support.ApiSupport;
import com.onboarding.account.support.AuthTestSupport;
import com.onboarding.account.support.DecisionFlow;
import com.onboarding.account.support.IdentityFlow;
import com.onboarding.account.support.IntegrationTest;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;

@IntegrationTest
class ReferralAcceptanceTest {

  @Autowired TestRestTemplate http;
  @Autowired WorkItemRunner runner;
  @Autowired ApplicationRepository applications;
  @Autowired JdbcTemplate jdbc;

  private ApiSupport.Registered inReview(String prefix) {
    return DecisionFlow.applicantAt(http, runner, applications, prefix, LifecycleState.MANUAL_REVIEW);
  }

  private long caseVersion(String analyst, UUID caseId) {
    return DecisionFlow.caseDetail(http, analyst, caseId).get("case").get("version").asLong();
  }

  @Test
  void applicantsGet403OnEveryAnalystEndpoint() {
    ApiSupport.Registered r = inReview("pep.");
    String applicant = AuthTestSupport.login(http, AuthTestSupport.applicant());
    UUID caseId = DecisionFlow.caseId(jdbc, r.applicationId());
    assertThat(ApiSupport.get(http, "/api/v1/referrals", applicant).getStatusCode().value()).isEqualTo(403);
    assertThat(ApiSupport.get(http, "/api/v1/referrals/" + caseId, applicant).getStatusCode().value()).isEqualTo(403);
    assertThat(DecisionFlow.decide(http, applicant, caseId, 0, "REFERRED", null, null).getStatusCode().value())
        .isEqualTo(403);
  }

  @Test
  void theQueueIsOrderedByDecisionTargetAndHoldsTheSeededCases() {
    String analyst = DecisionFlow.analystToken(http);
    JsonNode page = ApiSupport.get(http, "/api/v1/referrals?size=50", analyst).getBody();
    List<String> refs = new ArrayList<>();
    List<String> targets = new ArrayList<>();
    page.get("items").forEach(i -> {
      refs.add(i.get("caseReference").asText());
      targets.add(i.get("decisionTargetAt").asText());
    });
    assertThat(refs).contains("RC-1042", "RC-1051", "RC-1057", "RC-1060").doesNotContain("RC-1030");
    assertThat(targets).isSorted();
    assertThat(page.get("totalCount").asLong()).isGreaterThanOrEqualTo(4);
    JsonNode pep = ApiSupport.get(http, "/api/v1/referrals?trigger=PEP&size=50", analyst).getBody();
    pep.get("items").forEach(i -> assertThat(i.get("trigger").asText()).isEqualTo("PEP"));
  }

  @Test
  void assignClosesTheActiveAssignmentAndOpensTheNext() {
    ApiSupport.Registered r = inReview("pep.");
    String analyst = DecisionFlow.analystToken(http);
    UUID caseId = DecisionFlow.caseId(jdbc, r.applicationId());
    UUID patel = IdentityFlow.uuid(jdbc.queryForObject(
        "select id from onboarding_analyst where staff_subject_reference = 'staff-analyst-002'", byte[].class));
    UUID first = IdentityFlow.uuid(jdbc.queryForObject(
        "select id from onboarding_analyst where staff_subject_reference = 'staff-analyst-001'", byte[].class));
    for (UUID target : List.of(first, patel)) {
      long version = caseVersion(analyst, caseId);
      ResponseEntity<JsonNode> response = ApiSupport.call(http, HttpMethod.POST,
          "/api/v1/referrals/" + caseId + "/assignments", analyst, null,
          Map.of("analystId", target.toString(), "caseVersion", version));
      assertThat(response.getStatusCode().value()).isEqualTo(201);
    }
    JsonNode detail = DecisionFlow.caseDetail(http, analyst, caseId);
    assertThat(detail.get("assignments")).hasSize(2);
    long active = 0;
    for (JsonNode a : detail.get("assignments")) {
      active += a.path("unassignedAt").isMissingNode() || a.get("unassignedAt").isNull() ? 1 : 0;
    }
    assertThat(active).isEqualTo(1);
    assertThat(detail.get("case").get("currentAnalystId").asText()).isEqualTo(patel.toString());
  }

  @Test
  void aStaleCaseVersionIsAnOptimisticConflict() {
    ApiSupport.Registered r = inReview("pep.");
    String analyst = DecisionFlow.analystToken(http);
    UUID caseId = DecisionFlow.caseId(jdbc, r.applicationId());
    ResponseEntity<JsonNode> response = DecisionFlow.decide(http, analyst, caseId, caseVersion(analyst, caseId) + 7,
        "REFERRED", null, null);
    assertThat(response.getStatusCode().value()).isEqualTo(409);
    assertThat(response.getBody().get("code").asText()).isEqualTo("OPTIMISTIC_LOCK_CONFLICT");
  }

  @Test
  void aPepCaseIsApprovedOnlyByTheAnalystAndTheApplicantViewHidesTheAnalyst() {
    ApiSupport.Registered r = inReview("pep.");
    String analyst = DecisionFlow.analystToken(http);
    UUID caseId = DecisionFlow.caseId(jdbc, r.applicationId());
    ResponseEntity<JsonNode> response = DecisionFlow.decide(http, analyst, caseId, caseVersion(analyst, caseId),
        "APPROVED", null, null);
    assertThat(response.getStatusCode().value()).isEqualTo(201);
    assertThat(response.getBody().get("decision").get("decisionSource").asText()).isEqualTo("ANALYST");
    assertThat(response.getBody().get("application").get("lifecycleState").asText()).isEqualTo("APPROVED");
    assertThat(response.getBody().get("case").get("caseStatus").asText()).isEqualTo("DECIDED");
    List<String> events = jdbc.queryForList("select event_name from application_event where application_id = ? order by id",
        String.class, IdentityFlow.id(r.applicationId()));
    assertThat(events).contains("ReferralDecided", "DecisionIssued");
    JsonNode mine = ApiSupport.get(http, "/api/v1/decisions?applicationId=" + r.applicationId(), r.token()).getBody();
    assertThat(mine.get("items")).hasSize(1);
    JsonNode decision = mine.get("items").get(0);
    assertThat(decision.get("outcome").asText()).isEqualTo("APPROVED");
    assertThat(decision.get("analystId") == null || decision.get("analystId").isNull()).isTrue();
    assertThat(decision.get("decisionSource") == null || decision.get("decisionSource").isNull()).isTrue();
  }

  @Test
  void anApprovalIsRefusedWhileIdentityHasNotPassed() {
    ApiSupport.Registered r = inReview("idfail.");
    String analyst = DecisionFlow.analystToken(http);
    UUID caseId = DecisionFlow.caseId(jdbc, r.applicationId());
    ResponseEntity<JsonNode> response = DecisionFlow.decide(http, analyst, caseId, caseVersion(analyst, caseId),
        "APPROVED", null, null);
    assertThat(response.getStatusCode().value()).isEqualTo(409);
    assertThat(response.getBody().get("code").asText()).isEqualTo("GATE_NOT_PASSED");
    assertThat(applications.findById(r.applicationId()).orElseThrow().getLifecycleState())
        .isEqualTo(LifecycleState.MANUAL_REVIEW);
  }

  @Test
  void aDeclineReasonWithMarkupOrNoTextIsRejected() {
    ApiSupport.Registered r = inReview("pep.");
    String analyst = DecisionFlow.analystToken(http);
    UUID caseId = DecisionFlow.caseId(jdbc, r.applicationId());
    long v = caseVersion(analyst, caseId);
    assertThat(DecisionFlow.decide(http, analyst, caseId, v, "DECLINED", List.of("<b>no</b>"), null)
        .getStatusCode().value()).isEqualTo(400);
    assertThat(DecisionFlow.decide(http, analyst, caseId, v, "DECLINED", List.of("   "), null)
        .getStatusCode().value()).isEqualTo(400);
    assertThat(DecisionFlow.decide(http, analyst, caseId, v, "DECLINED", List.of("x".repeat(501)), null)
        .getStatusCode().value()).isEqualTo(400);
    assertThat(DecisionFlow.decide(http, analyst, caseId, v, "DECLINED", List.of(), null)
        .getStatusCode().value()).isEqualTo(400);
    assertThat(applications.findById(r.applicationId()).orElseThrow().getLifecycleState())
        .isEqualTo(LifecycleState.MANUAL_REVIEW);
  }

  @Test
  void aConsentedMarkerNeedsAReviewBeforeADeclineAndTheDeclineOffersTheBasicAccount() {
    ApiSupport.Registered r = inReview("pep.");
    ResponseEntity<JsonNode> need = ApiSupport.call(http, HttpMethod.POST,
        "/api/v1/applications/" + r.applicationId() + "/support-needs", r.token(), null,
        Map.of("supportNeedCategory", "EXTRA_DECISION_TIME", "supportNeedNote", "More time please", "consented", true));
    assertThat(need.getStatusCode().is2xxSuccessful()).isTrue();
    String analyst = DecisionFlow.analystToken(http);
    UUID caseId = DecisionFlow.caseId(jdbc, r.applicationId());
    JsonNode detail = DecisionFlow.caseDetail(http, analyst, caseId);
    assertThat(detail.get("case").get("consentedVulnerabilityMarker").asBoolean()).isTrue();
    String markerId = detail.get("supportNeeds").get(0).get("id").asText();

    ResponseEntity<JsonNode> blocked = DecisionFlow.decide(http, analyst, caseId, detail.get("case").get("version").asLong(),
        "DECLINED", List.of("We could not confirm your details."), null);
    assertThat(blocked.getStatusCode().value()).isEqualTo(409);
    assertThat(blocked.getBody().get("code").asText()).isEqualTo("VULNERABILITY_REVIEW_REQUIRED");

    ResponseEntity<JsonNode> review = ApiSupport.call(http, HttpMethod.POST,
        "/api/v1/referrals/" + caseId + "/vulnerability-reviews", analyst, null,
        Map.of("vulnerabilityMarkerId", markerId, "reviewOutcome", "NO_BARRIER_TO_DECISION"));
    assertThat(review.getStatusCode().value()).isEqualTo(201);
    String reviewId = review.getBody().get("id").asText();

    ResponseEntity<JsonNode> declined = DecisionFlow.decide(http, analyst, caseId, caseVersion(analyst, caseId),
        "DECLINED", List.of("We could not confirm your details."), reviewId);
    assertThat(declined.getStatusCode().value()).isEqualTo(201);
    JsonNode decision = declined.getBody().get("decision");
    assertThat(decision.get("basicAccountOffered").asBoolean()).isTrue();
    assertThat(decision.get("basicAccountOffer").get("offerStatus").asText()).isEqualTo("OFFERED");
    assertThat(decision.get("declineReasons")).hasSize(1);
    assertThat(declined.getBody().get("application").get("lifecycleState").asText()).isEqualTo("DECLINED");
    Integer offers = jdbc.queryForObject("select count(*) from basic_account_offer b join onboarding_decision d "
        + "on d.id = b.decision_id where d.application_id = ?", Integer.class, IdentityFlow.id(r.applicationId()));
    assertThat(offers).isEqualTo(1);
  }

  @Test
  void irisIsDeclinedByAnAnalystWithTwoReasonsAndABasicAccountOffer() {
    String iris = AuthTestSupport.login(http, AuthTestSupport.applicant("iris.novak"));
    JsonNode app = ApiSupport.get(http, "/api/v1/applications", iris).getBody().get("items").get(0);
    JsonNode decisions = ApiSupport.get(http, "/api/v1/decisions?applicationId=" + app.get("id").asText(), iris)
        .getBody().get("items");
    assertThat(decisions).hasSize(1);
    JsonNode d = decisions.get(0);
    assertThat(d.get("outcome").asText()).isEqualTo("DECLINED");
    assertThat(d.get("declineReasons").get(0).get("reasonText").asText())
        .isEqualTo("We could not match the address you gave with the records we hold for you.");
    assertThat(d.get("declineReasons").get(1).get("reasonText").asText())
        .isEqualTo("We were not able to confirm the source of the money you plan to pay in.");
    assertThat(d.get("basicAccountOffer").get("offerStatus").asText()).isEqualTo("OFFERED");
    String analyst = DecisionFlow.analystToken(http);
    JsonNode asAnalyst = ApiSupport.get(http, "/api/v1/decisions/" + d.get("id").asText(), analyst).getBody();
    assertThat(asAnalyst.get("decisionSource").asText()).isEqualTo("ANALYST");
  }
}
