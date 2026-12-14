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
class OpeningAcceptanceTest {

  @Autowired TestRestTemplate http;
  @Autowired WorkItemRunner runner;
  @Autowired ApplicationRepository applications;
  @Autowired JdbcTemplate jdbc;

  private ApiSupport.Registered approved() {
    return DecisionFlow.applicantAt(http, runner, applications, "clean.", LifecycleState.APPROVED);
  }

  private int count(String table, UUID applicationId) {
    return jdbc.queryForObject("select count(*) from " + table + " where application_id = ?", Integer.class,
        IdentityFlow.id(applicationId));
  }

  @Test
  void whenEveryGateFailsOpeningIs409AndCreatesNothing() {
    ApiSupport.Registered r = IdentityFlow.detailsCaptured(http, "clean.");
    jdbc.update("update application set lifecycle_state = 'APPROVED' where id = ?", IdentityFlow.id(r.applicationId()));
    ResponseEntity<JsonNode> response = DecisionFlow.requestOpening(http, r, ApiSupport.key());
    assertThat(response.getStatusCode().value()).isEqualTo(409);
    assertThat(response.getBody().get("code").asText()).isEqualTo("GATE_NOT_PASSED");
    List<String> failing = new ArrayList<>();
    response.getBody().get("failingGates").forEach(g -> failing.add(g.asText()));
    assertThat(failing).containsExactly("IDENTITY_PASSED", "SANCTIONS_PASSED", "CURRENT_TERMS_ACCEPTED",
        "ALL_DISCLOSURES_EVIDENCED");
    assertThat(jdbc.queryForObject("select count(*) from work_item where application_id = ? and work_type = 'ACCOUNT_OPEN'",
        Integer.class, IdentityFlow.id(r.applicationId()))).isZero();
    assertThat(count("account", r.applicationId())).isZero();
    JsonNode readiness = ApiSupport.get(http, "/api/v1/applications/" + r.applicationId() + "/opening-readiness",
        r.token()).getBody();
    assertThat(readiness.get("openingAllowed").asBoolean()).isFalse();
    assertThat(readiness.get("gates")).hasSize(6);
  }

  @Test
  void aRepeatedKeyOpensExactlyOneAccountWithMaskedIdentifiers() {
    ApiSupport.Registered r = approved();
    assertThat(DecisionFlow.acceptCurrentTerms(http, r).getStatusCode().value()).isEqualTo(201);
    ResponseEntity<JsonNode> payee = DecisionFlow.submitPayee(http, r, "Test Person", "20012345678");
    assertThat(payee.getStatusCode().value()).isEqualTo(201);
    assertThat(payee.getBody().get("linked").asBoolean()).isTrue();
    assertThat(payee.getBody().toString()).doesNotContain("20012345678");
    String key = ApiSupport.key();
    ResponseEntity<JsonNode> first = DecisionFlow.requestOpening(http, r, key);
    assertThat(first.getStatusCode().value()).isEqualTo(202);
    ResponseEntity<JsonNode> second = DecisionFlow.requestOpening(http, r, key);
    assertThat(second.getStatusCode().value()).isEqualTo(202);
    assertThat(second.getBody().get("workItemId").asText()).isEqualTo(first.getBody().get("workItemId").asText());
    IdentityFlow.runUntil(runner, applications, r.applicationId(), LifecycleState.ACCOUNT_OPENED);
    assertThat(count("account", r.applicationId())).isEqualTo(1);
    JsonNode account = ApiSupport.get(http, "/api/v1/applications/" + r.applicationId() + "/account", r.token()).getBody();
    assertThat(account.get("identifiers")).hasSize(2);
    account.get("identifiers").forEach(i -> assertThat(i.get("maskedValue").asText()).contains("*"));
    assertThat(account.get("coreBankingReference") == null || account.get("coreBankingReference").isNull()).isTrue();
    List<String> events = jdbc.queryForList("select event_name from application_event where application_id = ?",
        String.class, IdentityFlow.id(r.applicationId()));
    assertThat(events).contains("AccountOpened");
  }

  @Test
  void aCloseMatchIsRecordedButNotLinkedAndFundingNeedsALinkedPayee() {
    ApiSupport.Registered r = approved();
    ResponseEntity<JsonNode> close = DecisionFlow.submitPayee(http, r, "Test Persson", "20012345678");
    assertThat(close.getStatusCode().value()).isEqualTo(201);
    assertThat(close.getBody().get("linked").asBoolean()).isFalse();
    assertThat(close.getBody().get("payee").get("copResult").get("matchClassification").asText()).isEqualTo("CLOSE_MATCH");
    assertThat(close.getBody().get("payee").get("payeeStatus").asText()).isEqualTo("CHECKED");
    assertThat(count("payee_link", r.applicationId())).isZero();
    ResponseEntity<JsonNode> funding = ApiSupport.call(http, HttpMethod.POST,
        "/api/v1/applications/" + r.applicationId() + "/funding", r.token(), ApiSupport.key(),
        Map.of("amountMinor", 1000, "currencyCode", "GBP"));
    assertThat(funding.getStatusCode().value()).isEqualTo(409);
    assertThat(funding.getBody().get("code").asText()).isEqualTo("PAYEE_NOT_LINKED");
    assertThat(DecisionFlow.submitPayee(http, r, "Test Person", "20012345679").getBody().get("linked").asBoolean())
        .isTrue();
    ResponseEntity<JsonNode> ok = ApiSupport.call(http, HttpMethod.POST,
        "/api/v1/applications/" + r.applicationId() + "/funding", r.token(), ApiSupport.key(),
        Map.of("amountMinor", 1000, "currencyCode", "GBP"));
    assertThat(ok.getStatusCode().value()).isEqualTo(201);
    assertThat(ok.getBody().get("fundingStatus").asText()).isEqualTo("SUPPLIED");
  }

  @Test
  void aTermsVersionThatIsNotCurrentIsRefusedAndTheAnswerIsAConflict() {
    ApiSupport.Registered r = approved();
    ResponseEntity<JsonNode> response = ApiSupport.call(http, HttpMethod.POST,
        "/api/v1/applications/" + r.applicationId() + "/consents", r.token(), ApiSupport.key(),
        Map.of("termsVersionId", UUID.randomUUID().toString(), "termsAccepted", true,
            "acceptedDisclosureVersionIds", List.of(), "marketingOptIn", true, "channel", "WEB"));
    assertThat(response.getStatusCode().value()).isEqualTo(409);
    assertThat(response.getBody().get("code").asText()).isEqualTo("TERMS_VERSION_NOT_CURRENT");
    assertThat(count("consent_record", r.applicationId())).isZero();
  }

  @Test
  void marketingIsStoredSeparatelyAndNeverBlocksOpening() {
    ApiSupport.Registered r = approved();
    DecisionFlow.acceptCurrentTerms(http, r);
    DecisionFlow.submitPayee(http, r, "Test Person", "20012345678");
    JsonNode readiness = ApiSupport.get(http, "/api/v1/applications/" + r.applicationId() + "/opening-readiness",
        r.token()).getBody();
    assertThat(readiness.get("openingAllowed").asBoolean()).isTrue();
    assertThat(jdbc.queryForObject("select marketing_opt_in from consent_record where application_id = ?",
        Integer.class, IdentityFlow.id(r.applicationId()))).isZero();
  }

  @Test
  void seededPersonasShowTermsOpeningAndTheOpenedAccount() {
    String jonas = AuthTestSupport.login(http, AuthTestSupport.applicant("jonas.weber"));
    JsonNode jonasApp = ApiSupport.get(http, "/api/v1/applications", jonas).getBody().get("items").get(0);
    assertThat(jonasApp.get("lifecycleState").asText()).isEqualTo("APPROVED");
    String kira = AuthTestSupport.login(http, AuthTestSupport.applicant("kira.tan"));
    JsonNode kiraApp = ApiSupport.get(http, "/api/v1/applications", kira).getBody().get("items").get(0);
    assertThat(kiraApp.get("lifecycleState").asText()).isEqualTo("ACCOUNT_OPENED");
    JsonNode account = ApiSupport.get(http, "/api/v1/applications/" + kiraApp.get("id").asText() + "/account", kira)
        .getBody();
    assertThat(account.get("identifiers").toString()).contains("**-**-00").contains("****5678")
        .doesNotContain("12345678\"");
    String analyst = DecisionFlow.analystToken(http);
    JsonNode asAnalyst = ApiSupport.get(http, "/api/v1/accounts/" + account.get("id").asText(), analyst).getBody();
    assertThat(asAnalyst.get("coreBankingReference").asText()).isNotBlank();
  }
}
