package com.onboarding.account.seed;

import com.onboarding.account.dto.application.AddressInput;
import com.onboarding.account.dto.application.ApplicationResponse;
import com.onboarding.account.dto.application.DeclarationInput;
import com.onboarding.account.dto.application.EligibilityAnswerInput;
import com.onboarding.account.dto.application.IncomeInput;
import com.onboarding.account.dto.application.PersonalDetailsInput;
import com.onboarding.account.dto.application.SaveDetailsRequest;
import com.onboarding.account.model.LifecycleState;
import com.onboarding.account.security.CurrentUser;
import com.onboarding.account.service.AnalystService;
import com.onboarding.account.service.ApplicantService;
import com.onboarding.account.service.ApplicationService;
import com.onboarding.account.service.CatalogueSeedService;
import com.onboarding.account.service.EligibilityService;
import com.onboarding.account.service.IdentityScreeningSeedService;
import com.onboarding.account.service.OnboardingSeedService;
import com.onboarding.account.service.ProductService;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/**
 * FR-005 and FR-006 personas: iris.novak (declined by an analyst with a basic account offer), jonas.weber
 * (approved, ready for terms) and kira.tan (account opened). Idempotent.
 */
@Component
@SeedEnabled
@Order(70)
public class OnboardingSeeder implements ApplicationRunner {

  private final ApplicantService applicants;
  private final ProductService products;
  private final ApplicationService applications;
  private final EligibilityService eligibility;
  private final AnalystService analysts;
  private final IdentityScreeningSeedService identitySeed;
  private final OnboardingSeedService seed;

  public OnboardingSeeder(ApplicantService applicants, ProductService products, ApplicationService applications,
      EligibilityService eligibility, AnalystService analysts, IdentityScreeningSeedService identitySeed,
      OnboardingSeedService seed) {
    this.applicants = applicants;
    this.products = products;
    this.applications = applications;
    this.eligibility = eligibility;
    this.analysts = analysts;
    this.identitySeed = identitySeed;
    this.seed = seed;
  }

  @Override
  public void run(ApplicationArguments args) {
    UUID current = productId(CatalogueSeedService.CURRENT_ACCOUNT);
    UUID saver = productId(CatalogueSeedService.EASY_ACCESS_SAVER);
    UUID analyst = analysts.findIdByStaffReference("staff-analyst-001").orElseThrow();

    UUID iris = ready("iris.novak", "Iris", "Novak", current, "APP-48222");
    identitySeed.seedFailedIdentity(iris, "RC-1030", identitySeed.daysFromNow(3), analyst);
    seed.declineCase("RC-1030", analyst);

    UUID jonas = ready("jonas.weber", "Jonas", "Weber", saver, "APP-48223");
    identitySeed.seedApproved(jonas);

    UUID kira = ready("kira.tan", "Kira", "Tan", saver, "APP-48224");
    identitySeed.seedApproved(kira);
    seed.openAccount(kira, applicants.findIdByEmail("kira.tan@demo.local").orElseThrow(), "kira.tan@demo.local");
  }

  private UUID ready(String local, String given, String family, UUID productId, String reference) {
    String email = local + "@demo.local";
    UUID applicantId = applicants.findIdByEmail(email.toLowerCase(Locale.ROOT))
        .orElseThrow(() -> new IllegalStateException("Seed applicant missing: " + email));
    ApplicationResponse app = applications.startFor(applicantId, productId, reference);
    if (app.lifecycleState() == LifecycleState.STARTED) {
      CurrentUser user = new CurrentUser(applicantId, UUID.randomUUID(), email, "APPLICANT", applicantId,
          Set.of("APPLICANT"));
      eligibility.saveDetails(app.id(), user, details(given, family), "seed-" + local + "-details");
    }
    return app.id();
  }

  private UUID productId(String code) {
    return products.list(null, null, 0, 50).items().stream().filter(p -> p.productCode().equals(code)).findFirst()
        .orElseThrow(() -> new IllegalStateException("Seed product missing: " + code)).id();
  }

  private static SaveDetailsRequest details(String given, String family) {
    return new SaveDetailsRequest(null,
        List.of(new EligibilityAnswerInput("UK_RESIDENT_18_PLUS", "true"),
            new EligibilityAnswerInput("EXISTING_CUSTOMER", "false")),
        new PersonalDetailsInput(given, family, null, LocalDate.of(1990, 2, 14), "07700900300"),
        List.of(new AddressInput("12 High Street", null, "Leeds", "West Yorkshire", "LS1 4AB", "GB",
            LocalDate.of(2018, 3, 1), null, true)),
        new IncomeInput(3_200_000L, "GBP", "SALARY", "Salary paid monthly by my employer.", null),
        List.of(new DeclarationInput("OWN_BEHALF", "1.0", true), new DeclarationInput("UK_TAX_RESIDENT", "1.0", true),
            new DeclarationInput("INFORMATION_ACCURATE", "1.0", true)));
  }
}
