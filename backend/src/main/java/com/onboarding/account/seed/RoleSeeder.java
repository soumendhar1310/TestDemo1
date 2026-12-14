package com.onboarding.account.seed;

import com.onboarding.account.model.OnboardingRole;
import com.onboarding.account.service.AnalystService;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Component
@SeedEnabled
@Order(10)
public class RoleSeeder implements ApplicationRunner {

  private final AnalystService analysts;

  public RoleSeeder(AnalystService analysts) {
    this.analysts = analysts;
  }

  @Override
  public void run(ApplicationArguments args) {
    analysts.ensureRole(OnboardingRole.ONBOARDING_ANALYST,
        "Grants access to the referral case queue, case detail and decision recording.");
  }
}
