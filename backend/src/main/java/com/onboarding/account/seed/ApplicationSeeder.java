package com.onboarding.account.seed;

import com.onboarding.account.config.AppProperties;
import com.onboarding.account.dto.application.AddressInput;
import com.onboarding.account.dto.application.ApplicationResponse;
import com.onboarding.account.dto.application.DeclarationInput;
import com.onboarding.account.dto.application.EligibilityAnswerInput;
import com.onboarding.account.dto.application.IncomeInput;
import com.onboarding.account.dto.application.PersonalDetailsInput;
import com.onboarding.account.dto.application.RecordSupportNeedRequest;
import com.onboarding.account.dto.application.SaveDetailsRequest;
import com.onboarding.account.dto.product.ProductResponse;
import com.onboarding.account.model.LifecycleState;
import com.onboarding.account.model.SupportNeedCategory;
import com.onboarding.account.security.CurrentUser;
import com.onboarding.account.service.ApplicantService;
import com.onboarding.account.service.ApplicationService;
import com.onboarding.account.service.CatalogueSeedService;
import com.onboarding.account.service.EligibilityService;
import com.onboarding.account.service.ProductService;
import com.onboarding.account.service.SupportNeedService;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/**
 * Persona applications for FR-001/FR-002: amara.okafor (STARTED, current account, APP-48213), ben.carter (STARTED,
 * saver) and chloe.evans (DETAILS_CAPTURED, saver, with her details and consented support needs). Idempotent.
 * Later tasks attach the other personas' applications.
 */
@Component
@SeedEnabled
@Order(50)
public class ApplicationSeeder implements ApplicationRunner {

  static final String CHLOE_SAVE_KEY = "seed-chloe-evans-details";

  private final ApplicantService applicants;
  private final ProductService products;
  private final ApplicationService applications;
  private final EligibilityService eligibility;
  private final SupportNeedService supportNeeds;
  private final AppProperties properties;

  public ApplicationSeeder(ApplicantService applicants, ProductService products, ApplicationService applications,
      EligibilityService eligibility, SupportNeedService supportNeeds, AppProperties properties) {
    this.applicants = applicants;
    this.products = products;
    this.applications = applications;
    this.eligibility = eligibility;
    this.supportNeeds = supportNeeds;
    this.properties = properties;
  }

  @Override
  public void run(ApplicationArguments args) {
    UUID current = productId(CatalogueSeedService.CURRENT_ACCOUNT);
    UUID saver = productId(CatalogueSeedService.EASY_ACCESS_SAVER);
    applications.startFor(applicantId(properties.seed().email()), current, "APP-48213");
    applications.startFor(applicantId("ben.carter@demo.local"), saver, "APP-48214");

    UUID chloeId = applicantId("chloe.evans@demo.local");
    ApplicationResponse chloe = applications.startFor(chloeId, saver, "APP-48215");
    if (chloe.lifecycleState() == LifecycleState.STARTED) {
      CurrentUser asChloe = new CurrentUser(chloeId, UUID.randomUUID(), "chloe.evans@demo.local", "APPLICANT",
          chloeId, Set.of("APPLICANT"));
      eligibility.saveDetails(chloe.id(), asChloe, chloeDetails(), CHLOE_SAVE_KEY);
      supportNeeds.record(chloe.id(), asChloe,
          new RecordSupportNeedRequest(SupportNeedCategory.LARGE_PRINT, "Documents in large print", true));
      supportNeeds.record(chloe.id(), asChloe,
          new RecordSupportNeedRequest(SupportNeedCategory.EXTRA_DECISION_TIME, "Please allow extra time", true));
    }
  }

  private UUID applicantId(String email) {
    return applicants.findIdByEmail(email.trim().toLowerCase(java.util.Locale.ROOT))
        .orElseThrow(() -> new IllegalStateException("Seed applicant missing: " + email));
  }

  private UUID productId(String code) {
    ProductResponse found = products.list(null, null, 0, 50).items().stream()
        .filter(p -> p.productCode().equals(code)).findFirst()
        .orElseThrow(() -> new IllegalStateException("Seed product missing: " + code));
    return found.id();
  }

  private static SaveDetailsRequest chloeDetails() {
    return new SaveDetailsRequest(null,
        List.of(new EligibilityAnswerInput("UK_RESIDENT_18_PLUS", "true"),
            new EligibilityAnswerInput("EXISTING_CUSTOMER", "false")),
        new PersonalDetailsInput("Chloe", "Evans", null, LocalDate.of(1992, 6, 14), "07700900123"),
        List.of(new AddressInput("12 Mill Lane", null, "Leeds", "West Yorkshire", "LS1 4AP", "GB",
            LocalDate.of(2019, 3, 1), null, true)),
        new IncomeInput(3_200_000L, "GBP", "SALARY", "Salary paid monthly by my employer.", null),
        List.of(new DeclarationInput("OWN_BEHALF", "1.0", true), new DeclarationInput("UK_TAX_RESIDENT", "1.0", true),
            new DeclarationInput("INFORMATION_ACCURATE", "1.0", true)));
  }
}
