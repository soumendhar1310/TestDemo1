package com.onboarding.account.seed;

import com.onboarding.account.config.AppProperties;
import com.onboarding.account.model.OnboardingRole;
import com.onboarding.account.service.AnalystService;
import com.onboarding.account.service.UserAccountService;
import java.time.Instant;
import java.util.Locale;
import java.util.UUID;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/** Seeds analyst@demo.local and r.patel@demo.local (both use the analyst seed password). Idempotent. */
@Component
@SeedEnabled
@Order(30)
public class AnalystSeeder implements ApplicationRunner {

  static final Instant EFFECTIVE_FROM = Instant.parse("2026-01-01T00:00:00Z");

  private final AnalystService analysts;
  private final UserAccountService accounts;
  private final AppProperties properties;

  public AnalystSeeder(AnalystService analysts, UserAccountService accounts, AppProperties properties) {
    this.analysts = analysts;
    this.accounts = accounts;
    this.properties = properties;
  }

  @Override
  public void run(ApplicationArguments args) {
    AppProperties.Seed seed = properties.seed();
    seedAnalyst(seed.analystEmail(), "staff-analyst-001", "Onboarding Analyst", seed.analystPassword());
    seedAnalyst("r.patel@demo.local", "staff-analyst-002", "R. Patel", seed.analystPassword());
  }

  private void seedAnalyst(String email, String staffReference, String displayName, String password) {
    UUID analystId = analysts.ensureAnalyst(staffReference, displayName);
    analysts.ensureAssignment(analystId, OnboardingRole.ONBOARDING_ANALYST, EFFECTIVE_FROM);
    String login = email.trim().toLowerCase(Locale.ROOT);
    if (!accounts.loginExists(login)) {
      accounts.createAnalystLogin(login, analystId, password);
    }
  }
}
