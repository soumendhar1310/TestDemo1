package com.onboarding.account.support;

import com.onboarding.account.model.Applicant;
import com.onboarding.account.model.OnboardingAnalyst;
import com.onboarding.account.model.PolicySetting;
import com.onboarding.account.model.PolicyValueType;
import com.onboarding.account.model.ApprovalStatus;
import com.onboarding.account.model.UserCredential;
import java.nio.ByteBuffer;
import java.time.Instant;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;

/** Entity factories with real field names, plus raw inserts for tables whose entities arrive in later tasks. */
public final class TestData {

  /** bcrypt of a throwaway value, long enough for ck_uc_password_bcrypt. */
  public static final String BCRYPT_HASH = "$2a$12$abcdefghijklmnopqrstuuABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789a";

  private TestData() {}

  public static Applicant applicant() {
    String unique = UUID.randomUUID().toString().substring(0, 8);
    return new Applicant(UUID.randomUUID(), "Test", "Applicant", "test." + unique + "@demo.local", "+440000000000");
  }

  public static OnboardingAnalyst analyst() {
    String unique = UUID.randomUUID().toString().substring(0, 8);
    return new OnboardingAnalyst(UUID.randomUUID(), "staff-test-" + unique, "Test Analyst", true);
  }

  public static UserCredential applicantCredential(Applicant applicant) {
    return UserCredential.forApplicant(UUID.randomUUID(), applicant.getEmail(), applicant.getId(), BCRYPT_HASH);
  }

  public static PolicySetting policy(String key, String value) {
    return new PolicySetting(key, PolicyValueType.INTEGER, value, ApprovalStatus.ASSUMPTION, "test policy", "TEST");
  }

  /** Inserts a product and an application row (the Application entity arrives in a later task). */
  public static UUID insertApplication(JdbcTemplate jdbc, UUID applicantId) {
    UUID productId = UUID.randomUUID();
    UUID applicationId = UUID.randomUUID();
    long now = Instant.now().toEpochMilli();
    String suffix = applicationId.toString().substring(0, 8);
    jdbc.update("insert into product (id, product_code, product_type, display_name, is_active, created_at, updated_at, version) "
        + "values (?, ?, 'CURRENT', 'Test product', 1, ?, ?, 0)", bytes(productId), "T-" + suffix, now, now);
    jdbc.update("insert into application (id, application_reference, applicant_id, product_id, lifecycle_state, "
        + "active_marker, started_at, created_at, updated_at, version) values (?, ?, ?, ?, 'STARTED', 'ACTIVE', ?, ?, ?, 0)",
        bytes(applicationId), "APP-T" + suffix, bytes(applicantId), bytes(productId), now, now, now);
    return applicationId;
  }

  public static byte[] bytes(UUID id) {
    return ByteBuffer.allocate(16).putLong(id.getMostSignificantBits()).putLong(id.getLeastSignificantBits()).array();
  }
}
