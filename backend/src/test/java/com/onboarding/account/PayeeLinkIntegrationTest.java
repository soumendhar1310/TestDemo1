package com.onboarding.account;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.JsonNode;
import com.onboarding.account.model.LifecycleState;
import com.onboarding.account.repository.ApplicationRepository;
import com.onboarding.account.service.WorkItemRunner;
import com.onboarding.account.support.ApiSupport;
import com.onboarding.account.support.DecisionFlow;
import com.onboarding.account.support.IdentityFlow;
import com.onboarding.account.support.IntegrationTest;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;

/** A payee link cannot exist without a recorded Confirmation of Payee result. */
@IntegrationTest
class PayeeLinkIntegrationTest {

  @Autowired TestRestTemplate http;
  @Autowired WorkItemRunner runner;
  @Autowired ApplicationRepository applications;
  @Autowired JdbcTemplate jdbc;

  @Test
  void aLinkNeedsAResultRow() {
    ApiSupport.Registered r = DecisionFlow.applicantAt(http, runner, applications, "clean.", LifecycleState.APPROVED);
    ResponseEntity<JsonNode> response = DecisionFlow.submitPayee(http, r, "Test Person", "20012345678");
    assertThat(response.getBody().get("linked").asBoolean()).isTrue();
    byte[] payee = jdbc.queryForObject("select id from payee_details where application_id = ?", byte[].class,
        IdentityFlow.id(r.applicationId()));
    Integer results = jdbc.queryForObject("select count(*) from confirmation_of_payee_result where payee_id = ?",
        Integer.class, (Object) payee);
    assertThat(results).isEqualTo(1);
    assertThat(jdbc.queryForObject("select count(*) from payee_link l join confirmation_of_payee_result c "
        + "on c.id = l.cop_result_id where l.payee_id = ? and c.result_status = 'RECORDED'", Integer.class,
        (Object) payee)).isEqualTo(1);
  }

  @Test
  void aLinkToAMissingResultIsRejectedByTheDatabase() {
    ApiSupport.Registered r = DecisionFlow.applicantAt(http, runner, applications, "clean.", LifecycleState.APPROVED);
    DecisionFlow.submitPayee(http, r, "Test Persson", "20012345678");
    byte[] payee = jdbc.queryForObject("select id from payee_details where application_id = ?", byte[].class,
        IdentityFlow.id(r.applicationId()));
    assertThatThrownBy(() -> jdbc.update("insert into payee_link (id, application_id, payee_id, cop_result_id, "
        + "linked_at, created_at, updated_at, version) values (?, ?, ?, ?, ?, ?, ?, 0)",
        IdentityFlow.id(UUID.randomUUID()), IdentityFlow.id(r.applicationId()), payee,
        IdentityFlow.id(UUID.randomUUID()), Instant.now().toString(), Instant.now().toString(),
        Instant.now().toString())).isInstanceOf(org.springframework.dao.DataAccessException.class)
        .hasMessageContaining("FOREIGN KEY");
  }

  @Test
  void anUnavailableGatewayIs503WithTheResultRecordedAndNoLink() {
    ApiSupport.Registered r = DecisionFlow.applicantAt(http, runner, applications, "clean.", LifecycleState.APPROVED);
    ResponseEntity<JsonNode> response = DecisionFlow.submitPayee(http, r, "Test Person", "20010000");
    assertThat(response.getStatusCode().value()).isEqualTo(503);
    assertThat(jdbc.queryForObject("select count(*) from payee_link where application_id = ?", Integer.class,
        IdentityFlow.id(r.applicationId()))).isZero();
    assertThat(jdbc.queryForObject("select count(*) from confirmation_of_payee_result c join payee_details p "
        + "on p.id = c.payee_id where p.application_id = ? and c.result_status = 'UNAVAILABLE'", Integer.class,
        IdentityFlow.id(r.applicationId()))).isEqualTo(1);
    assertThat(applications.findById(r.applicationId()).orElseThrow().getLifecycleState())
        .isEqualTo(LifecycleState.APPROVED);
  }
}
