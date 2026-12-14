package com.onboarding.account.service;

import com.onboarding.account.model.DisclosureKind;
import com.onboarding.account.model.DisclosureVersion;
import com.onboarding.account.model.Product;
import com.onboarding.account.model.ProductTermsDisclosure;
import com.onboarding.account.model.ProductTermsVersion;
import com.onboarding.account.model.ProductType;
import com.onboarding.account.model.RuleDomain;
import com.onboarding.account.model.RulesetVersion;
import com.onboarding.account.repository.DisclosureVersionRepository;
import com.onboarding.account.repository.ProductRepository;
import com.onboarding.account.repository.ProductTermsDisclosureRepository;
import com.onboarding.account.repository.ProductTermsVersionRepository;
import com.onboarding.account.repository.RulesetVersionRepository;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Idempotent catalogue seed (products, rule set, terms and disclosures), values taken from the wireframes. */
@Service
public class CatalogueSeedService {

  public static final String CURRENT_ACCOUNT = "EVERYDAY_CURRENT";
  public static final String EASY_ACCESS_SAVER = "EASY_ACCESS_SAVER";
  public static final String BASIC_ACCOUNT = "BASIC_BANK_ACCOUNT";
  public static final String ELIGIBILITY_RULESET = "ELIG-2025.1";
  public static final String SAVER_TERMS_VERSION = "v3.2";

  private final ProductRepository products;
  private final RulesetVersionRepository rulesets;
  private final ProductTermsVersionRepository terms;
  private final DisclosureVersionRepository disclosures;
  private final ProductTermsDisclosureRepository links;
  private final Clock clock;

  public CatalogueSeedService(ProductRepository products, RulesetVersionRepository rulesets,
      ProductTermsVersionRepository terms, DisclosureVersionRepository disclosures,
      ProductTermsDisclosureRepository links, Clock clock) {
    this.products = products;
    this.rulesets = rulesets;
    this.terms = terms;
    this.disclosures = disclosures;
    this.links = links;
    this.clock = clock;
  }

  @Transactional
  public void seed() {
    Instant now = Instant.now(clock).truncatedTo(ChronoUnit.MILLIS);
    LocalDate inForce = LocalDate.of(2025, 11, 1);
    if (rulesets.findByRuleDomainAndVersionLabel(RuleDomain.ELIGIBILITY, ELIGIBILITY_RULESET).isEmpty()) {
      rulesets.save(new RulesetVersion(UUID.randomUUID(), RuleDomain.ELIGIBILITY, ELIGIBILITY_RULESET, now,
          "sandbox rules engine, eligibility", true));
    }
    product(CURRENT_ACCOUNT, ProductType.CURRENT, "Everyday Current Account",
        "For paying bills, getting paid and spending day to day. Debit card, online and mobile banking. No monthly fee.",
        "0.50% AER (variable)", 50, "Instantly, by debit card, online and mobile banking and cash machines", now);
    Product saver = product(EASY_ACCESS_SAVER, ProductType.SAVINGS, "Easy Access Saver",
        "For putting money aside and earning interest. Pay in and withdraw online whenever you like. No monthly fee.",
        "4.10% AER (variable)", 410, "Withdraw online at any time to your nominated bank account", now);
    product(BASIC_ACCOUNT, ProductType.BASIC_BANK, "Basic Bank Account",
        "A simple account for everyday money, with no overdraft and no monthly fee.", null, null,
        "Instantly, by debit card, online banking and cash machines", now);

    ProductTermsVersion saverTerms = terms.findByProductIdAndVersionNumber(saver.getId(), SAVER_TERMS_VERSION)
        .orElseGet(() -> terms.save(new ProductTermsVersion(UUID.randomUUID(), saver.getId(), SAVER_TERMS_VERSION,
            inForce, "terms/easy-access-saver/v3.2")));
    disclosure(saver, saverTerms, DisclosureKind.CONSUMER_DUTY, "Who this account is for", "who-for-v3.2",
        "disclosures/easy-access-saver/who-for-v3.2", inForce, 1, true);
    disclosure(saver, saverTerms, DisclosureKind.CONSUMER_DUTY, "What it costs", "costs-v3.2",
        "disclosures/easy-access-saver/costs-v3.2", inForce, 2, true);
    disclosure(saver, saverTerms, DisclosureKind.CONSUMER_DUTY, "What support we give", "support-v3.2",
        "disclosures/easy-access-saver/support-v3.2", inForce, 3, true);
    disclosure(saver, saverTerms, DisclosureKind.PRODUCT_INFORMATION, "Key facts", "key-facts-v3.2",
        "disclosures/easy-access-saver/key-facts-v3.2", inForce, 4, true);
  }

  private Product product(String code, ProductType type, String name, String summary, String rate, Integer bps,
      String access, Instant now) {
    return products.findByProductCode(code).orElseGet(() -> products.save(new Product(UUID.randomUUID(), code, type,
        name, summary, rate, bps, access, true, now)));
  }

  private void disclosure(Product product, ProductTermsVersion termsVersion, DisclosureKind kind, String title,
      String label, String reference, LocalDate from, int order, boolean required) {
    DisclosureVersion d = disclosures.findByProductIdAndDisclosureKindAndVersionLabel(product.getId(), kind, label)
        .orElseGet(() -> disclosures.save(new DisclosureVersion(UUID.randomUUID(), product.getId(), kind, title,
            label, from, reference)));
    boolean linked = links.findByTermsVersionIdOrderByDisplayOrderAsc(termsVersion.getId()).stream()
        .anyMatch(l -> l.getDisclosureVersionId().equals(d.getId()));
    if (!linked) {
      links.save(new ProductTermsDisclosure(UUID.randomUUID(), termsVersion.getId(), d.getId(), order, required));
    }
  }
}
