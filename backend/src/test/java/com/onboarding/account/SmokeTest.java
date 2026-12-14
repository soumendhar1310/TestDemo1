package com.onboarding.account;

import static org.assertj.core.api.Assertions.assertThat;

import com.onboarding.account.support.AuthTestSupport;
import com.onboarding.account.support.IntegrationTest;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

@IntegrationTest
class SmokeTest {

  private static final ParameterizedTypeReference<Map<String, Object>> MAP = new ParameterizedTypeReference<>() {};

  @Autowired TestRestTemplate http;

  private ResponseEntity<Map<String, Object>> get(String path, String token) {
    return http.exchange(path, HttpMethod.GET,
        new HttpEntity<>(token == null ? null : AuthTestSupport.bearer(token)), MAP);
  }

  @Test
  void applicantLogsInAndReadsMe() {
    String token = AuthTestSupport.login(http, AuthTestSupport.applicant());
    ResponseEntity<Map<String, Object>> me = get("/api/v1/auth/me", token);
    assertThat(me.getStatusCode()).isEqualTo(HttpStatus.OK);
    assertThat(me.getBody()).containsEntry("loginName", AuthTestSupport.applicant().loginName())
        .containsEntry("principalType", "APPLICANT");
  }

  @Test
  void analystLoginCarriesTheAnalystRole() {
    String token = AuthTestSupport.login(http, AuthTestSupport.analyst());
    Map<String, Object> body = get("/api/v1/auth/me", token).getBody();
    assertThat(body).containsEntry("principalType", "ANALYST");
    assertThat(body.get("roles")).isEqualTo(List.of("ONBOARDING_ANALYST"));
    assertThat(AuthTestSupport.login(http, AuthTestSupport.analyst("r.patel"))).isNotBlank();
  }

  @Test
  void loginResponseShapeAndCorrelationEcho() {
    ResponseEntity<Map<String, Object>> login =
        AuthTestSupport.loginRaw(http, AuthTestSupport.applicant(), AuthTestSupport.freshClientAddress());
    assertThat(login.getBody()).containsKeys("token", "tokenType", "expiresAt", "principal");
    assertThat(login.getBody()).containsEntry("tokenType", "Bearer");
    assertThat(login.getHeaders().getFirst("X-Correlation-ID")).isNotBlank();
    assertThat(login.getHeaders().getFirst("X-Content-Type-Options")).isEqualTo("nosniff");
    assertThat(login.getHeaders().getFirst("X-Frame-Options")).isEqualTo("DENY");
    assertThat(login.getHeaders().getFirst("Strict-Transport-Security")).contains("max-age");
  }

  @Test
  void anonymousRequestGetsProblemJson() {
    ResponseEntity<Map<String, Object>> me = get("/api/v1/auth/me", null);
    assertThat(me.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    assertThat(me.getHeaders().getContentType().toString()).startsWith("application/problem+json");
    assertThat(me.getBody()).containsEntry("code", "UNAUTHENTICATED").containsKey("correlationId");
  }

  @Test
  void logoutRevokesTheSessionImmediately() {
    String token = AuthTestSupport.login(http, AuthTestSupport.applicant("ben.carter"));
    ResponseEntity<Void> out = http.exchange("/api/v1/auth/logout", HttpMethod.POST,
        new HttpEntity<>(AuthTestSupport.bearer(token)), Void.class);
    assertThat(out.getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
    assertThat(get("/api/v1/auth/me", token).getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
  }

  @Test
  void wrongPasswordIsRejectedWithGenericProblem() {
    ResponseEntity<Map<String, Object>> r = AuthTestSupport.loginRaw(http,
        new AuthTestSupport.Persona(AuthTestSupport.applicant().loginName(), "wrong-password"),
        AuthTestSupport.freshClientAddress());
    assertThat(r.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    assertThat(r.getBody()).containsEntry("code", "UNAUTHENTICATED");
  }

  @Test
  void invalidBodyIsAValidationProblem() {
    ResponseEntity<Map<String, Object>> r = http.exchange("/api/v1/auth/login", HttpMethod.POST,
        new HttpEntity<>(Map.of("loginName", "", "password", "")), MAP);
    assertThat(r.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    assertThat(r.getBody()).containsEntry("code", "VALIDATION_FAILED");
    assertThat((List<?>) r.getBody().get("errors")).isNotEmpty();
  }

  @Test
  void healthProbesAreOpen() {
    assertThat(http.getForEntity("/actuator/health/readiness", String.class).getStatusCode()).isEqualTo(HttpStatus.OK);
    assertThat(http.getForEntity("/actuator/health/liveness", String.class).getStatusCode()).isEqualTo(HttpStatus.OK);
  }
}
