package com.onboarding.account.support;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;

/** Drives the analyst and opening endpoints through the real API with the real seed logins. */
public final class DecisionFlow {

  private DecisionFlow() {}

  public static String analystToken(TestRestTemplate http) {
    return AuthTestSupport.login(http, AuthTestSupport.analyst());
  }

  public static UUID caseId(JdbcTemplate jdbc, UUID applicationId) {
    return IdentityFlow.uuid(jdbc.queryForObject("select id from referral_case where application_id = ?",
        byte[].class, IdentityFlow.id(applicationId)));
  }

  public static JsonNode caseDetail(TestRestTemplate http, String analyst, UUID caseId) {
    return ApiSupport.get(http, "/api/v1/referrals/" + caseId, analyst).getBody();
  }

  public static ResponseEntity<JsonNode> decide(TestRestTemplate http, String analyst, UUID caseId, long version,
      String outcome, List<String> reasons, String reviewId) {
    Map<String, Object> body = new java.util.HashMap<>();
    body.put("outcome", outcome);
    body.put("caseVersion", version);
    if (reasons != null) {
      body.put("declineReasons", reasons.stream().map(t -> Map.of("reasonText", t)).toList());
    }
    if (reviewId != null) {
      body.put("vulnerabilityReviewId", reviewId);
    }
    return ApiSupport.call(http, HttpMethod.POST, "/api/v1/referrals/" + caseId + "/decisions", analyst,
        ApiSupport.key(), body);
  }

  /** A registered applicant whose email starts with {@code prefix}, driven to {@code target} by the runner. */
  public static ApiSupport.Registered applicantAt(TestRestTemplate http, com.onboarding.account.service.WorkItemRunner runner,
      com.onboarding.account.repository.ApplicationRepository applications, String prefix,
      com.onboarding.account.model.LifecycleState target) {
    ApiSupport.Registered r = IdentityFlow.detailsCaptured(http, prefix);
    IdentityFlow.startCheck(http, r);
    IdentityFlow.runUntil(runner, applications, r.applicationId(), target);
    return r;
  }

  public static long applicationVersion(TestRestTemplate http, ApiSupport.Registered r) {
    return ApiSupport.get(http, "/api/v1/applications/" + r.applicationId(), r.token()).getBody().get("version")
        .asLong();
  }

  public static ResponseEntity<JsonNode> acceptCurrentTerms(TestRestTemplate http, ApiSupport.Registered r) {
    UUID product = ApiSupport.productId(http, "EASY_ACCESS_SAVER");
    JsonNode terms = ApiSupport.get(http, "/api/v1/products/" + product + "/current-terms", r.token()).getBody();
    List<String> ids = new java.util.ArrayList<>();
    terms.get("disclosures").forEach(d -> ids.add(d.get("disclosureVersionId").asText()));
    return ApiSupport.call(http, HttpMethod.POST, "/api/v1/applications/" + r.applicationId() + "/consents",
        r.token(), ApiSupport.key(), Map.of("termsVersionId", terms.get("termsVersionId").asText(),
            "termsAccepted", true, "acceptedDisclosureVersionIds", ids, "marketingOptIn", false, "channel", "WEB"));
  }

  public static ResponseEntity<JsonNode> submitPayee(TestRestTemplate http, ApiSupport.Registered r, String name,
      String account) {
    return ApiSupport.call(http, HttpMethod.POST, "/api/v1/applications/" + r.applicationId() + "/payees", r.token(),
        ApiSupport.key(), Map.of("payeeName", name, "accountValue", account));
  }

  public static ResponseEntity<JsonNode> requestOpening(TestRestTemplate http, ApiSupport.Registered r, String key) {
    return ApiSupport.call(http, HttpMethod.POST, "/api/v1/applications/" + r.applicationId() + "/account-opening",
        r.token(), key, Map.of("applicationVersion", applicationVersion(http, r)));
  }
}
