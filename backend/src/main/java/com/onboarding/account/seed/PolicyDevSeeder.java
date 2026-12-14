package com.onboarding.account.seed;

import com.onboarding.account.service.PolicyAdminService;
import java.util.LinkedHashMap;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/**
 * Development only. Writes clearly marked ASSUMPTION values for policy keys that are still PENDING_APPROVAL so
 * flows can run. Keys not listed here stay pending and fail safe with POLICY_NOT_CONFIGURED.
 */
@Component
@SeedEnabled
@Order(20)
public class PolicyDevSeeder implements ApplicationRunner {

  private static final Logger LOG = LoggerFactory.getLogger(PolicyDevSeeder.class);

  static final Map<String, String> ASSUMPTIONS = assumptions();

  private final PolicyAdminService policies;

  public PolicyDevSeeder(PolicyAdminService policies) {
    this.policies = policies;
  }

  private static Map<String, String> assumptions() {
    Map<String, String> m = new LinkedHashMap<>();
    m.put("auth.session.inactivity_timeout.minutes", "30");
    m.put("auth.login.rate_limit.max_attempts", "5");
    m.put("auth.login.rate_limit.window.seconds", "900");
    m.put("application.resumption.token_ttl.hours", "168");
    m.put("application.abandonment.inactivity.days", "30");
    m.put("application.status.refetch_interval.seconds", "5");
    m.put("screening.match.thresholds", "match>=0.85");
    m.put("risk.rating.thresholds", "medium>=40;high>=70");
    m.put("referral.decision_target.hours", "72");
    m.put("adapter.timeout.rules_engine.ms", "3000");
    m.put("adapter.timeout.cop.ms", "3000");
    m.put("work_item.max_attempts", "5");
    m.put("work_item.retry_backoff.seconds", "5");
    m.put("idempotency.retention.hours", "24");
    m.put("api.page.max_size", "50");
    return m;
  }

  @Override
  public void run(ApplicationArguments args) {
    int written = 0;
    for (Map.Entry<String, String> e : ASSUMPTIONS.entrySet()) {
      if (policies.assumeIfPending(e.getKey(), e.getValue())) {
        written++;
      }
    }
    LOG.info("Development policy seed: {} ASSUMPTION value(s) written", written);
  }
}
