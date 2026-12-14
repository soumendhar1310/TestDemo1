package com.onboarding.account.support;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import com.onboarding.account.model.LifecycleState;
import com.onboarding.account.repository.ApplicationRepository;
import com.onboarding.account.service.WorkItemRunner;
import java.time.Duration;
import java.util.UUID;
import java.util.function.BooleanSupplier;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;

/** Drives an applicant through the real endpoints and the work item runner. */
public final class IdentityFlow {

  private IdentityFlow() {}

  /** SQLite stores UUID columns as 16-byte blobs, so raw SQL must bind bytes. */
  public static byte[] id(UUID id) {
    java.nio.ByteBuffer b = java.nio.ByteBuffer.allocate(16);
    b.putLong(id.getMostSignificantBits()).putLong(id.getLeastSignificantBits());
    return b.array();
  }

  public static UUID uuid(byte[] bytes) {
    java.nio.ByteBuffer b = java.nio.ByteBuffer.wrap(bytes);
    return new UUID(b.getLong(), b.getLong());
  }

  /** Registers an applicant whose email starts with {@code prefix}, saves details, returns the registration. */
  public static ApiSupport.Registered detailsCaptured(TestRestTemplate http, String prefix) {
    UUID product = ApiSupport.productId(http, "EASY_ACCESS_SAVER");
    ApiSupport.Registered r = ApiSupport.register(http, product,
        prefix + UUID.randomUUID().toString().substring(0, 8) + "@demo.local");
    ResponseEntity<JsonNode> saved = ApiSupport.call(http, HttpMethod.PUT,
        "/api/v1/applications/" + r.applicationId() + "/details", r.token(), ApiSupport.key(),
        ApiSupport.validDetails());
    assertThat(saved.getStatusCode().value()).isEqualTo(200);
    return r;
  }

  public static ResponseEntity<JsonNode> startCheck(TestRestTemplate http, ApiSupport.Registered r) {
    return ApiSupport.call(http, HttpMethod.POST, "/api/v1/applications/" + r.applicationId() + "/identity-checks",
        r.token(), ApiSupport.key(), null);
  }

  public static JsonNode status(TestRestTemplate http, ApiSupport.Registered r) {
    return ApiSupport.get(http, "/api/v1/applications/" + r.applicationId() + "/status", r.token()).getBody();
  }

  /** Runs due work items until the application reaches {@code target} (or the time runs out). */
  public static void runUntil(WorkItemRunner runner, ApplicationRepository applications, UUID applicationId,
      LifecycleState target) {
    until(() -> {
      runner.runDueNow();
      return applications.findById(applicationId).orElseThrow().getLifecycleState() == target;
    });
    assertThat(applications.findById(applicationId).orElseThrow().getLifecycleState()).isEqualTo(target);
  }

  public static void until(BooleanSupplier condition) {
    long deadline = System.nanoTime() + Duration.ofSeconds(20).toNanos();
    while (System.nanoTime() < deadline) {
      if (condition.getAsBoolean()) {
        return;
      }
      try {
        Thread.sleep(50);
      } catch (InterruptedException e) {
        Thread.currentThread().interrupt();
        return;
      }
    }
  }
}
