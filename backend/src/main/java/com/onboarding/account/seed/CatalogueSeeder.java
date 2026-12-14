package com.onboarding.account.seed;

import com.onboarding.account.service.CatalogueSeedService;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/** Products, the active ELIGIBILITY rule set, current terms and disclosures. Idempotent. */
@Component
@SeedEnabled
@Order(30)
public class CatalogueSeeder implements ApplicationRunner {

  private final CatalogueSeedService catalogue;

  public CatalogueSeeder(CatalogueSeedService catalogue) {
    this.catalogue = catalogue;
  }

  @Override
  public void run(ApplicationArguments args) {
    catalogue.seed();
  }
}
