package com.onboarding.account;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import com.onboarding.account.repository.ApplicationRepository;
import com.onboarding.account.support.ApiSupport;
import com.onboarding.account.support.ApiSupport.Registered;
import com.onboarding.account.support.AuthTestSupport;
import com.onboarding.account.support.IntegrationTest;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;

/** FR-001 and FR-002 over HTTP, through the real login and start endpoints. */
@IntegrationTest
class ApplicationAcceptanceTest {

  private static final String APPS = "/api/v1/applications";

  @Autowired TestRestTemplate http;
  @Autowired ApplicationRepository applications;

  private UUID saver() {
    return ApiSupport.productId(http, "EASY_ACCESS_SAVER");
  }

  private String login(AuthTestSupport.Persona persona) {
    return AuthTestSupport.login(http, persona);
  }

  @Test
  void startCreatesOneStartedApplicationWithSessionAndLocation() {
    String email = ApiSupport.uniqueEmail();
    ResponseEntity<JsonNode> response = ApiSupport.call(http, HttpMethod.POST, APPS, null, ApiSupport.key(),
        ApiSupport.startBody(saver(), email));

    assertThat(response.getStatusCode().value()).isEqualTo(201);
    JsonNode body = response.getBody();
    assertThat(body.get("restored").asBoolean()).isFalse();
    assertThat(body.get("application").get("lifecycleState").asText()).isEqualTo("STARTED");
    assertThat(body.get("application").get("applicationReference").asText()).startsWith("APP-");
    assertThat(body.get("session").get("tokenType").asText()).isEqualTo("Bearer");
    assertThat(body.get("resumptionToken").asText()).isNotBlank();
    assertThat(response.getHeaders().getLocation().getPath())
        .isEqualTo(APPS + "/" + body.get("application").get("id").asText());
    // the new session works
    assertThat(ApiSupport.get(http, "/api/v1/auth/me", body.get("session").get("token").asText())
        .getStatusCode().value()).isEqualTo(200);
  }

  @Test
  void startingAgainRestoresTheSameApplicationWithNoDuplicate() {
    Registered r = ApiSupport.register(http, saver());
    ResponseEntity<JsonNode> again = ApiSupport.call(http, HttpMethod.POST, APPS, r.token(), ApiSupport.key(),
        ApiSupport.startBody(saver(), null));

    assertThat(again.getStatusCode().value()).isEqualTo(200);
    assertThat(again.getBody().get("restored").asBoolean()).isTrue();
    assertThat(again.getBody().get("application").get("id").asText()).isEqualTo(r.applicationId().toString());
    assertThat(applications.findByApplicantId(r.applicantId(), Pageable.unpaged()).getTotalElements()).isEqualTo(1);
  }

  @Test
  void aReplayedKeyReturnsTheStoredResultWithTheReplayHeader() {
    String email = ApiSupport.uniqueEmail();
    String key = ApiSupport.key();
    Map<String, Object> body = ApiSupport.startBody(saver(), email);
    ResponseEntity<JsonNode> first = ApiSupport.call(http, HttpMethod.POST, APPS, null, key, body);
    ResponseEntity<JsonNode> replay = ApiSupport.call(http, HttpMethod.POST, APPS, null, key, body);

    assertThat(first.getStatusCode().value()).isEqualTo(201);
    assertThat(first.getHeaders().getFirst("Idempotency-Replayed")).isNull();
    assertThat(replay.getStatusCode().value()).isEqualTo(200);
    assertThat(replay.getHeaders().getFirst("Idempotency-Replayed")).isEqualTo("true");
    assertThat(replay.getBody().get("application").get("id")).isEqualTo(first.getBody().get("application").get("id"));
  }

  @Test
  void aMissingIdempotencyKeyIsABadRequestAndAnExistingEmailIsAConflict() {
    assertThat(ApiSupport.call(http, HttpMethod.POST, APPS, null, null, ApiSupport.startBody(saver(),
        ApiSupport.uniqueEmail())).getStatusCode().value()).isEqualTo(400);

    String email = ApiSupport.uniqueEmail();
    ApiSupport.call(http, HttpMethod.POST, APPS, null, ApiSupport.key(), ApiSupport.startBody(saver(), email));
    ResponseEntity<JsonNode> duplicate = ApiSupport.call(http, HttpMethod.POST, APPS, null, ApiSupport.key(),
        ApiSupport.startBody(saver(), email));
    assertThat(duplicate.getStatusCode().value()).isEqualTo(409);
    assertThat(duplicate.getBody().get("code").asText()).isEqualTo("DUPLICATE_APPLICANT");
  }

  @Test
  void startWithoutRegistrationOrTokenIs401AndAnUnknownProductIs404() {
    assertThat(ApiSupport.call(http, HttpMethod.POST, APPS, null, ApiSupport.key(), ApiSupport.startBody(saver(), null))
        .getStatusCode().value()).isEqualTo(401);
    assertThat(ApiSupport.call(http, HttpMethod.POST, APPS, null, ApiSupport.key(),
        ApiSupport.startBody(UUID.randomUUID(), ApiSupport.uniqueEmail())).getStatusCode().value()).isEqualTo(404);
  }

  @Test
  void registrationFieldErrorsAreReportedInErrors() {
    Map<String, Object> body = new HashMap<>();
    body.put("productId", saver().toString());
    body.put("registration", Map.of("givenName", "A", "familyName", "B", "email", "not-an-email", "password", "short"));
    ResponseEntity<JsonNode> response = ApiSupport.call(http, HttpMethod.POST, APPS, null, ApiSupport.key(), body);

    assertThat(response.getStatusCode().value()).isEqualTo(400);
    assertThat(response.getBody().toString()).as("body").contains("VALIDATION_FAILED");
    assertThat(response.getBody().get("errors").toString()).contains("registration.email", "registration.password");
  }

  @Test
  void resumeRestoresIssuesASessionAndRotatesTheToken() {
    Registered r = ApiSupport.register(http, saver());
    ResponseEntity<JsonNode> resumed = ApiSupport.call(http, HttpMethod.POST, APPS + "/resume", null, null,
        Map.of("resumptionToken", r.resumptionToken()));

    assertThat(resumed.getStatusCode().value()).isEqualTo(200);
    assertThat(resumed.getBody().get("restored").asBoolean()).isTrue();
    assertThat(resumed.getBody().get("application").get("id").asText()).isEqualTo(r.applicationId().toString());
    assertThat(resumed.getBody().get("resumptionToken").asText()).isNotEqualTo(r.resumptionToken());
    assertThat(ApiSupport.get(http, APPS + "/" + r.applicationId(), resumed.getBody().get("session").get("token")
        .asText()).getStatusCode().value()).isEqualTo(200);

    ResponseEntity<JsonNode> old = ApiSupport.call(http, HttpMethod.POST, APPS + "/resume", null, null,
        Map.of("resumptionToken", r.resumptionToken()));
    assertThat(old.getStatusCode().value()).isEqualTo(401);
    assertThat(old.getBody().get("code").asText()).isEqualTo("RESUMPTION_TOKEN_INVALID");
  }

  @Test
  void readsAreProtectedByAuthenticationAndOwnership() {
    Registered owner = ApiSupport.register(http, saver());
    Registered other = ApiSupport.register(http, saver());
    String path = APPS + "/" + owner.applicationId();

    assertThat(ApiSupport.get(http, path, null).getStatusCode().value()).isEqualTo(401);
    assertThat(ApiSupport.get(http, path, owner.token()).getStatusCode().value()).isEqualTo(200);
    assertThat(ApiSupport.get(http, path, other.token()).getStatusCode().value()).isEqualTo(403);
    assertThat(ApiSupport.get(http, APPS + "/" + UUID.randomUUID(), owner.token()).getStatusCode().value())
        .isEqualTo(404);
    assertThat(ApiSupport.get(http, path + "/details", other.token()).getStatusCode().value()).isEqualTo(403);
    assertThat(ApiSupport.get(http, path, login(AuthTestSupport.analyst())).getStatusCode().value()).isEqualTo(200);
  }

  @Test
  void listsReturnTheEnvelopeAndAnalystsMayListOnlyByIds() {
    Registered r = ApiSupport.register(http, saver());
    ResponseEntity<JsonNode> mine = ApiSupport.get(http, APPS, r.token());
    assertThat(mine.getStatusCode().value()).isEqualTo(200);
    assertThat(mine.getBody().get("items")).hasSize(1);
    assertThat(mine.getBody().get("totalCount").asLong()).isEqualTo(1);
    assertThat(mine.getBody().has("page")).isTrue();
    assertThat(mine.getBody().has("pageSize")).isTrue();

    String analyst = login(AuthTestSupport.analyst());
    assertThat(ApiSupport.get(http, APPS, analyst).getStatusCode().value()).isEqualTo(403);
    ResponseEntity<JsonNode> byIds = ApiSupport.get(http, APPS + "?ids=" + r.applicationId() + "," + UUID.randomUUID(),
        analyst);
    assertThat(byIds.getStatusCode().value()).isEqualTo(200);
    assertThat(byIds.getBody().get("items")).hasSize(1);

    List<String> many = java.util.stream.IntStream.range(0, 101).mapToObj(i -> UUID.randomUUID().toString()).toList();
    assertThat(ApiSupport.get(http, APPS + "?ids=" + String.join(",", many), analyst).getStatusCode().value())
        .isEqualTo(400);
  }

  @Test
  void saveDetailsMovesToDetailsCapturedAndTheDetailsReadBack() {
    Registered r = ApiSupport.register(http, saver());
    String path = APPS + "/" + r.applicationId() + "/details";
    ResponseEntity<JsonNode> saved = ApiSupport.call(http, HttpMethod.PUT, path, r.token(), ApiSupport.key(),
        ApiSupport.validDetails());

    assertThat(saved.getStatusCode().value()).isEqualTo(200);
    assertThat(saved.getBody().get("application").get("lifecycleState").asText()).isEqualTo("DETAILS_CAPTURED");
    assertThat(saved.getBody().get("eligibility").get("isEligible").asBoolean()).isTrue();
    assertThat(saved.getBody().get("application").get("version").asLong()).isGreaterThan(r.version());

    JsonNode details = ApiSupport.get(http, path, r.token()).getBody();
    assertThat(details.get("personalDetails").get("dateOfBirth").asText()).isEqualTo("1990-03-27");
    assertThat(details.get("addresses")).hasSize(1);
    assertThat(details.get("income").get("currencyCode").asText()).isEqualTo("GBP");
    assertThat(details.get("declarations")).hasSize(3);
    assertThat(details.get("eligibility").get("rulesetVersionLabel").asText()).isNotBlank();
  }

  @Test
  void invalidDetailsAre400WithErrorsAndTheStateStaysStarted() {
    Registered r = ApiSupport.register(http, saver());
    Map<String, Object> body = ApiSupport.validDetails();
    body.put("declarations", List.of(ApiSupport.declaration("OWN_BEHALF")));
    ResponseEntity<JsonNode> response = ApiSupport.call(http, HttpMethod.PUT, APPS + "/" + r.applicationId()
        + "/details", r.token(), ApiSupport.key(), body);

    assertThat(response.getStatusCode().value()).isEqualTo(400);
    assertThat(response.getBody().get("errors").toString()).contains("declarations.UK_TAX_RESIDENT");
    assertThat(ApiSupport.get(http, APPS + "/" + r.applicationId(), r.token()).getBody().get("lifecycleState")
        .asText()).isEqualTo("STARTED");
  }

  @Test
  void aStaleApplicationVersionIs409() {
    Registered r = ApiSupport.register(http, saver());
    Map<String, Object> body = ApiSupport.validDetails();
    body.put("applicationVersion", r.version() + 3);
    ResponseEntity<JsonNode> response = ApiSupport.call(http, HttpMethod.PUT, APPS + "/" + r.applicationId()
        + "/details", r.token(), ApiSupport.key(), body);

    assertThat(response.getStatusCode().value()).isEqualTo(409);
    assertThat(response.getBody().get("code").asText()).isEqualTo("OPTIMISTIC_LOCK_CONFLICT");
  }

  @Test
  void aReplayedSaveReturnsTheStoredResultAndAnotherApplicantCannotSave() {
    Registered r = ApiSupport.register(http, saver());
    Registered other = ApiSupport.register(http, saver());
    String path = APPS + "/" + r.applicationId() + "/details";
    String key = ApiSupport.key();
    ApiSupport.call(http, HttpMethod.PUT, path, r.token(), key, ApiSupport.validDetails());
    ResponseEntity<JsonNode> replay = ApiSupport.call(http, HttpMethod.PUT, path, r.token(), key,
        ApiSupport.validDetails());

    assertThat(replay.getStatusCode().value()).isEqualTo(200);
    assertThat(replay.getHeaders().getFirst("Idempotency-Replayed")).isEqualTo("true");
    assertThat(ApiSupport.call(http, HttpMethod.PUT, path, other.token(), ApiSupport.key(),
        ApiSupport.validDetails()).getStatusCode().value()).isEqualTo(403);
    assertThat(ApiSupport.call(http, HttpMethod.PUT, path, null, ApiSupport.key(), ApiSupport.validDetails())
        .getStatusCode().value()).isEqualTo(401);
  }

  @Test
  void supportNeedsNeedConsentAndAreOnePerCategory() {
    Registered r = ApiSupport.register(http, saver());
    String path = APPS + "/" + r.applicationId() + "/support-needs";

    ResponseEntity<JsonNode> refused = ApiSupport.call(http, HttpMethod.POST, path, r.token(), null,
        Map.of("supportNeedCategory", "LARGE_PRINT", "consented", false));
    assertThat(refused.getStatusCode().value()).isEqualTo(400);
    assertThat(refused.getBody().get("errors").toString()).contains("consented");

    Map<String, Object> ok = Map.of("supportNeedCategory", "LARGE_PRINT", "supportNeedNote", "Large print", "consented", true);
    ResponseEntity<JsonNode> created = ApiSupport.call(http, HttpMethod.POST, path, r.token(), null, ok);
    ResponseEntity<JsonNode> again = ApiSupport.call(http, HttpMethod.POST, path, r.token(), null, ok);
    assertThat(created.getStatusCode().value()).isEqualTo(201);
    assertThat(again.getStatusCode().value()).isEqualTo(200);
    assertThat(again.getBody().get("id")).isEqualTo(created.getBody().get("id"));

    JsonNode details = ApiSupport.get(http, APPS + "/" + r.applicationId() + "/details", r.token()).getBody();
    assertThat(details.get("supportNeeds")).hasSize(1);
    assertThat(ApiSupport.get(http, APPS + "/" + r.applicationId(), r.token()).getBody().get("lifecycleState")
        .asText()).isEqualTo("STARTED");
  }

  @Test
  void eligibilityRequirementsNeedAnApplicant() {
    JsonNode saver = ApiSupport.product(http, "EASY_ACCESS_SAVER");
    String path = "/api/v1/products/" + saver.get("id").asText() + "/eligibility-requirements";
    Registered r = ApiSupport.register(http, saver());

    assertThat(ApiSupport.get(http, path, null).getStatusCode().value()).isEqualTo(401);
    ResponseEntity<JsonNode> ok = ApiSupport.get(http, path, r.token());
    assertThat(ok.getStatusCode().value()).isEqualTo(200);
    assertThat(ok.getBody().get("questions")).isNotEmpty();
    assertThat(ok.getBody().get("declarations")).hasSize(3);
    assertThat(ok.getBody().get("supportNeedCategories")).hasSize(4);
    assertThat(ok.getBody().get("rulesetVersionLabel").asText()).isNotBlank();
    assertThat(ApiSupport.get(http, "/api/v1/products/" + UUID.randomUUID() + "/eligibility-requirements", r.token())
        .getStatusCode().value()).isEqualTo(404);
  }
}
