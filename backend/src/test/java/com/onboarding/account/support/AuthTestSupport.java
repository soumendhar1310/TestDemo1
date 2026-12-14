package com.onboarding.account.support;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.Properties;
import java.util.concurrent.atomic.AtomicInteger;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

/** Logs in through the REAL {@code POST /api/v1/auth/login} with the seed credentials from dev.env. */
public final class AuthTestSupport {

  public record Persona(String loginName, String password) {}

  private static final Properties DEV_ENV = load();
  private static final AtomicInteger ADDRESS = new AtomicInteger(1);

  private AuthTestSupport() {}

  private static Properties load() {
    Properties p = new Properties();
    try (Reader r = Files.newBufferedReader(Path.of("dev.env"))) {
      p.load(r);
    } catch (IOException e) {
      throw new IllegalStateException("backend/dev.env is required by the tests", e);
    }
    return p;
  }

  public static Persona applicant() {
    return new Persona(DEV_ENV.getProperty("APP_SEED_EMAIL"), DEV_ENV.getProperty("APP_SEED_PASSWORD"));
  }

  /** Any other seeded applicant persona (they share APP_SEED_PASSWORD). */
  public static Persona applicant(String emailLocalPart) {
    return new Persona(emailLocalPart + "@demo.local", DEV_ENV.getProperty("APP_SEED_PASSWORD"));
  }

  public static Persona analyst() {
    return new Persona(DEV_ENV.getProperty("APP_SEED_ANALYST_EMAIL"), DEV_ENV.getProperty("APP_SEED_ANALYST_PASSWORD"));
  }

  public static Persona analyst(String emailLocalPart) {
    return new Persona(emailLocalPart + "@demo.local", DEV_ENV.getProperty("APP_SEED_ANALYST_PASSWORD"));
  }

  /** A distinct client address per call so the per-address rate limit never couples unrelated tests. */
  public static String freshClientAddress() {
    int n = ADDRESS.getAndIncrement();
    return "10.20." + (n / 250) + "." + (n % 250 + 1);
  }

  public static ResponseEntity<Map<String, Object>> loginRaw(TestRestTemplate http, Persona persona, String address) {
    HttpHeaders headers = new HttpHeaders();
    headers.setContentType(MediaType.APPLICATION_JSON);
    headers.set("X-Forwarded-For", address);
    Map<String, String> body = Map.of("loginName", persona.loginName(), "password", persona.password());
    return http.exchange("/api/v1/auth/login", HttpMethod.POST, new HttpEntity<>(body, headers),
        new org.springframework.core.ParameterizedTypeReference<Map<String, Object>>() {});
  }

  /** Returns the bearer token. */
  public static String login(TestRestTemplate http, Persona persona) {
    ResponseEntity<Map<String, Object>> response = loginRaw(http, persona, freshClientAddress());
    assertThat(response.getStatusCode().value()).as("login of %s", persona.loginName()).isEqualTo(200);
    Map<String, Object> body = response.getBody();
    assertThat(body).isNotNull();
    return (String) body.get("token");
  }

  public static HttpHeaders bearer(String token) {
    HttpHeaders headers = new HttpHeaders();
    headers.setBearerAuth(token);
    return headers;
  }
}
