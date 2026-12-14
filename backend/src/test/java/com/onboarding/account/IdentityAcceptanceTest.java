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
import java.time.LocalDate;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;

@IntegrationTest
class IdentityAcceptanceTest {

  @Autowired TestRestTemplate http;
  @Autowired WorkItemRunner runner;
  @Autowired ApplicationRepository applications;
  @Autowired JdbcTemplate jdbc;

  private String path(ApiSupport.Registered r, String suffix) {
    return "/api/v1/applications/" + r.applicationId() + suffix;
  }

  @Test
  void startingTheCheckReturns202WithAReceiptAndNeverCallsTheProviderInline() {
    ApiSupport.Registered r = IdentityFlow.detailsCaptured(http, "plain.");
    ResponseEntity<JsonNode> response = IdentityFlow.startCheck(http, r);

    assertThat(response.getStatusCode().value()).isEqualTo(202);
    JsonNode receipt = response.getBody();
    assertThat(receipt.get("workType").asText()).isEqualTo("IDENTITY_CHECK");
    assertThat(receipt.get("applicationState").asText()).isEqualTo("IDENTITY_PENDING");
    assertThat(receipt.get("workItemId").asText()).isNotBlank();
    assertThat(receipt.get("correlationId").asText()).isNotBlank();
    // nothing has run yet: the verification is PENDING
    JsonNode identity = ApiSupport.get(http, path(r, "/identity"), r.token()).getBody();
    assertThat(identity.get("verification").get("verificationResult").asText()).isEqualTo("PENDING");
    assertThat(identity.get("applicationState").asText()).isEqualTo("IDENTITY_PENDING");
  }

  @Test
  void aReplayedKeyReturnsTheSameReceiptAndMarksTheReplay() {
    ApiSupport.Registered r = IdentityFlow.detailsCaptured(http, "plain.");
    String key = ApiSupport.key();
    ResponseEntity<JsonNode> first = ApiSupport.call(http, HttpMethod.POST, path(r, "/identity-checks"), r.token(), key, null);
    ResponseEntity<JsonNode> second = ApiSupport.call(http, HttpMethod.POST, path(r, "/identity-checks"), r.token(), key, null);
    assertThat(second.getStatusCode().value()).isEqualTo(202);
    assertThat(second.getHeaders().getFirst("Idempotency-Replayed")).isEqualTo("true");
    assertThat(second.getBody().get("workItemId")).isEqualTo(first.getBody().get("workItemId"));
  }

  @Test
  void aCleanApplicantPassesIdentityAndMovesOnThroughScreeningToApproved() {
    ApiSupport.Registered r = IdentityFlow.detailsCaptured(http, "clean.");
    IdentityFlow.startCheck(http, r);
    IdentityFlow.runUntil(runner, applications, r.applicationId(), LifecycleState.APPROVED);
    JsonNode status = IdentityFlow.status(http, r);
    assertThat(status.get("identityProgress").asText()).isEqualTo("COMPLETED");
    assertThat(status.get("checksProgress").asText()).isEqualTo("COMPLETED");
    assertThat(status.get("checksDelayed").asBoolean()).isFalse();
  }

  @Test
  void anExpiredDocumentIsRejectedWith400DocumentExpired() {
    ApiSupport.Registered r = IdentityFlow.detailsCaptured(http, "unavail.");
    IdentityFlow.startCheck(http, r);
    ResponseEntity<JsonNode> response = ApiSupport.call(http, HttpMethod.POST, path(r, "/identity-documents"),
        r.token(), ApiSupport.key(), Map.of("documentType", "PASSPORT",
            "expiryDate", LocalDate.now().minusDays(1).toString(), "captureReference", "vault/doc-1"));
    assertThat(response.getStatusCode().value()).isEqualTo(400);
    assertThat(response.getBody().get("code").asText()).isEqualTo("DOCUMENT_EXPIRED");
  }

  @Test
  void aValidFallbackDocumentIsRecordedByReferenceAndPassesWhenTheDigitalRouteIsUnavailable() {
    ApiSupport.Registered r = IdentityFlow.detailsCaptured(http, "unavail.");
    IdentityFlow.startCheck(http, r);
    ResponseEntity<JsonNode> response = ApiSupport.call(http, HttpMethod.POST, path(r, "/identity-documents"),
        r.token(), ApiSupport.key(), Map.of("documentType", "DRIVING_LICENCE",
            "expiryDate", LocalDate.now().plusYears(3).toString(), "captureReference", "vault/doc-2"));
    assertThat(response.getStatusCode().value()).isEqualTo(202);
    assertThat(response.getBody().get("document").get("validationStatus").asText()).isEqualTo("RECEIVED");
    assertThat(response.getBody().get("document").has("content")).isFalse();
    assertThat(response.getBody().get("workItem").get("workType").asText()).isEqualTo("IDENTITY_CHECK");

    // the document passes identity; sandbox screening for an unavail. applicant is unavailable, so it waits in SCREENING
    IdentityFlow.runUntil(runner, applications, r.applicationId(), LifecycleState.SCREENING);
    JsonNode identity = ApiSupport.get(http, path(r, "/identity"), r.token()).getBody();
    assertThat(identity.get("verification").get("method").asText()).isEqualTo("DOCUMENT");
    assertThat(identity.get("documents").get(0).get("validationStatus").asText()).isEqualTo("ACCEPTED");
  }

  @Test
  void aDisallowedDocumentTypeIsRejected() {
    ApiSupport.Registered r = IdentityFlow.detailsCaptured(http, "unavail.");
    IdentityFlow.startCheck(http, r);
    ResponseEntity<JsonNode> response = ApiSupport.call(http, HttpMethod.POST, path(r, "/identity-documents"),
        r.token(), ApiSupport.key(), Map.of("documentType", "NATIONAL_ID", "expiryDate", "2040-01-01"));
    assertThat(response.getStatusCode().value()).isEqualTo(400);
  }

  @Test
  void anotherApplicantGets403AnUnknownApplicationGets404AndAnonymousGets401() {
    ApiSupport.Registered owner = IdentityFlow.detailsCaptured(http, "plain.");
    String other = AuthTestSupport.login(http, AuthTestSupport.applicant("ben.carter"));
    assertThat(ApiSupport.call(http, HttpMethod.POST, path(owner, "/identity-checks"), other, ApiSupport.key(), null)
        .getStatusCode().value()).isEqualTo(403);
    assertThat(ApiSupport.get(http, path(owner, "/identity"), other).getStatusCode().value()).isEqualTo(403);
    assertThat(ApiSupport.call(http, HttpMethod.POST,
        "/api/v1/applications/" + UUID.randomUUID() + "/identity-checks", owner.token(), ApiSupport.key(), null)
        .getStatusCode().value()).isEqualTo(404);
    assertThat(ApiSupport.call(http, HttpMethod.POST, path(owner, "/identity-checks"), null, ApiSupport.key(), null)
        .getStatusCode().value()).isEqualTo(401);
  }

  @Test
  void aStartedApplicationCannotStartTheCheckAndStaysUnchanged() {
    UUID product = ApiSupport.productId(http, "EASY_ACCESS_SAVER");
    ApiSupport.Registered r = ApiSupport.register(http, product);
    ResponseEntity<JsonNode> response = IdentityFlow.startCheck(http, r);
    assertThat(response.getStatusCode().value()).isEqualTo(409);
    assertThat(response.getBody().get("code").asText()).isEqualTo("INVALID_STATE_TRANSITION");
    assertThat(applications.findById(r.applicationId()).orElseThrow().getLifecycleState())
        .isEqualTo(LifecycleState.STARTED);
  }

  @Test
  void whenTheProviderIsUnavailableTheStateIsUnchangedAndTheWorkRetries() {
    ApiSupport.Registered r = IdentityFlow.detailsCaptured(http, "unavail.");
    IdentityFlow.startCheck(http, r);
    IdentityFlow.until(() -> {
      runner.runDueNow();
      return "RETRY_WAIT".equals(jdbc.queryForObject(
          "select work_status from work_item where application_id = ? and work_type = 'IDENTITY_CHECK'",
          String.class, IdentityFlow.id(r.applicationId())));
    });
    assertThat(applications.findById(r.applicationId()).orElseThrow().getLifecycleState())
        .isEqualTo(LifecycleState.IDENTITY_PENDING);
    JsonNode identity = ApiSupport.get(http, path(r, "/identity"), r.token()).getBody();
    assertThat(identity.get("verification").get("verificationResult").asText()).isEqualTo("UNAVAILABLE");
    assertThat(identity.get("verification").path("verifiedAt").isMissingNode()
        || identity.get("verification").path("verifiedAt").isNull()).isTrue();
    assertThat(IdentityFlow.status(http, r).get("checksDelayed").asBoolean()).isTrue();
  }

  @Test
  void passcodeAndBiometricEndpointsFollowTheContract() {
    UUID product = ApiSupport.productId(http, "EASY_ACCESS_SAVER");
    ApiSupport.Registered r = ApiSupport.register(http, product);
    assertThat(ApiSupport.call(http, HttpMethod.PUT, "/api/v1/auth/passcode", r.token(), null,
        Map.of("passcode", "12ab56")).getStatusCode().value()).isEqualTo(400);
    assertThat(ApiSupport.call(http, HttpMethod.PUT, "/api/v1/auth/passcode", r.token(), null,
        Map.of("passcode", "123456")).getStatusCode().value()).isEqualTo(204);
    assertThat(ApiSupport.call(http, HttpMethod.POST, "/api/v1/auth/passcode/verify", r.token(), null,
        Map.of("passcode", "123456")).getStatusCode().value()).isEqualTo(204);
    ResponseEntity<JsonNode> wrong = ApiSupport.call(http, HttpMethod.POST, "/api/v1/auth/passcode/verify",
        r.token(), null, Map.of("passcode", "654321"));
    assertThat(wrong.getStatusCode().value()).isEqualTo(401);
    assertThat(wrong.getBody().get("code").asText()).isEqualTo("INVALID_CREDENTIALS");
    String hash = jdbc.queryForObject("select passcode_hash from user_credential where applicant_id = ?",
        String.class, IdentityFlow.id(r.applicantId()));
    assertThat(hash).startsWith("$2").doesNotContain("123456");

    String enrol = "/api/v1/applicants/" + r.applicantId() + "/biometric-enrolment";
    ResponseEntity<JsonNode> ok = ApiSupport.call(http, HttpMethod.PUT, enrol, r.token(), null,
        Map.of("enrolmentStatus", "ENROLLED", "secureStoreReference", "vault/bio-1"));
    assertThat(ok.getStatusCode().value()).isEqualTo(200);
    assertThat(ok.getBody().get("enrolmentStatus").asText()).isEqualTo("ENROLLED");
    assertThat(ApiSupport.call(http, HttpMethod.PUT, enrol, r.token(), null,
        Map.of("enrolmentStatus", "REVOKED")).getStatusCode().value()).isEqualTo(200);
    assertThat(jdbc.queryForObject("select count(*) from biometric_enrollment_reference where applicant_id = ?",
        Integer.class, IdentityFlow.id(r.applicantId()))).isEqualTo(1);
    String foreign = "/api/v1/applicants/" + UUID.randomUUID() + "/biometric-enrolment";
    assertThat(ApiSupport.call(http, HttpMethod.PUT, foreign, r.token(), null,
        Map.of("enrolmentStatus", "REVOKED")).getStatusCode().value()).isEqualTo(403);
  }

  @Test
  void repeatedWrongPasscodesAreRateLimited() {
    UUID product = ApiSupport.productId(http, "EASY_ACCESS_SAVER");
    ApiSupport.Registered r = ApiSupport.register(http, product);
    ApiSupport.call(http, HttpMethod.PUT, "/api/v1/auth/passcode", r.token(), null, Map.of("passcode", "123456"));
    for (int i = 0; i < 5; i++) {
      assertThat(ApiSupport.call(http, HttpMethod.POST, "/api/v1/auth/passcode/verify", r.token(), null,
          Map.of("passcode", "000000")).getStatusCode().value()).isEqualTo(401);
    }
    assertThat(ApiSupport.call(http, HttpMethod.POST, "/api/v1/auth/passcode/verify", r.token(), null,
        Map.of("passcode", "123456")).getStatusCode().value()).isEqualTo(429);
  }
}
