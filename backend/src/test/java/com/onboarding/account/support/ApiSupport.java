package com.onboarding.account.support;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

/** HTTP helpers for feature tests: JSON calls with optional bearer token and Idempotency-Key. */
public final class ApiSupport {

  public static final String PASSWORD = "A-long-passw0rd!";

  /** A registered applicant with a started application. */
  public record Registered(String token, String email, UUID applicantId, UUID applicationId, String resumptionToken,
      long version) {}

  private ApiSupport() {}

  public static ResponseEntity<JsonNode> call(TestRestTemplate http, HttpMethod method, String path, String token,
      String idempotencyKey, Object body) {
    HttpHeaders headers = new HttpHeaders();
    headers.setContentType(MediaType.APPLICATION_JSON);
    headers.set("X-Forwarded-For", AuthTestSupport.freshClientAddress());
    if (token != null) {
      headers.setBearerAuth(token);
    }
    if (idempotencyKey != null) {
      headers.set("Idempotency-Key", idempotencyKey);
    }
    return http.exchange(path, method, new HttpEntity<>(body, headers), JsonNode.class);
  }

  public static ResponseEntity<JsonNode> get(TestRestTemplate http, String path, String token) {
    return call(http, HttpMethod.GET, path, token, null, null);
  }

  public static String key() {
    return "key-" + UUID.randomUUID();
  }

  public static JsonNode product(TestRestTemplate http, String productCode) {
    JsonNode items = get(http, "/api/v1/products", null).getBody().get("items");
    for (JsonNode item : items) {
      if (productCode.equals(item.get("productCode").asText())) {
        return item;
      }
    }
    throw new IllegalStateException("Product not seeded: " + productCode);
  }

  public static UUID productId(TestRestTemplate http, String productCode) {
    return UUID.fromString(product(http, productCode).get("id").asText());
  }

  public static Map<String, Object> registration(String email) {
    return Map.of("givenName", "Test", "familyName", "Person", "email", email, "password", PASSWORD);
  }

  public static String uniqueEmail() {
    return "reg." + UUID.randomUUID().toString().substring(0, 8) + "@demo.local";
  }

  public static Map<String, Object> startBody(UUID productId, String email) {
    Map<String, Object> body = new HashMap<>();
    body.put("productId", productId.toString());
    if (email != null) {
      body.put("registration", registration(email));
    }
    return body;
  }

  /** Registers a new applicant through the real start endpoint. */
  public static Registered register(TestRestTemplate http, UUID productId) {
    return register(http, productId, uniqueEmail());
  }

  /** Registers with a chosen email, for example {@code pep.xxxx@demo.local} to select a sandbox behaviour. */
  public static Registered register(TestRestTemplate http, UUID productId, String email) {
    ResponseEntity<JsonNode> response =
        call(http, HttpMethod.POST, "/api/v1/applications", null, key(), startBody(productId, email));
    if (response.getStatusCode().value() != 201) {
      throw new IllegalStateException("Registration failed: " + response.getStatusCode() + " " + response.getBody());
    }
    JsonNode body = response.getBody();
    JsonNode application = body.get("application");
    return new Registered(body.get("session").get("token").asText(), email,
        UUID.fromString(application.get("applicantId").asText()), UUID.fromString(application.get("id").asText()),
        body.get("resumptionToken").asText(), application.get("version").asLong());
  }

  public static Map<String, Object> validDetails() {
    Map<String, Object> body = new HashMap<>();
    body.put("eligibilityAnswers", List.of(Map.of("questionCode", "UK_RESIDENT_18_PLUS", "answer", "true"),
        Map.of("questionCode", "EXISTING_CUSTOMER", "answer", "false")));
    body.put("personalDetails", Map.of("givenName", "Test", "familyName", "Person", "dateOfBirth", "1990-03-27",
        "phone", "07700900000"));
    body.put("addresses", List.of(Map.of("addressLine1", "1 High Street", "townCity", "Leeds", "postcode", "LS1 4AP",
        "countryCode", "GB", "residentFrom", "2018-01-01", "isCurrent", true)));
    body.put("income", Map.of("annualIncomeMinor", 3_000_000, "currencyCode", "GBP", "sourceOfFundsCategory", "SALARY"));
    body.put("declarations", List.of(declaration("OWN_BEHALF"), declaration("UK_TAX_RESIDENT"),
        declaration("INFORMATION_ACCURATE")));
    return body;
  }

  public static Map<String, Object> declaration(String type) {
    return Map.of("declarationType", type, "declarationVersion", "1.0", "isAffirmed", true);
  }
}
