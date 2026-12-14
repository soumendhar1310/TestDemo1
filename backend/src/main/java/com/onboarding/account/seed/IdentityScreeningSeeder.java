package com.onboarding.account.seed;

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
import com.onboarding.account.service.AnalystService;
import com.onboarding.account.service.ApplicantService;
import com.onboarding.account.service.ApplicationService;
import com.onboarding.account.service.CatalogueSeedService;
import com.onboarding.account.service.EligibilityService;
import com.onboarding.account.service.IdentityScreeningSeedService;
import com.onboarding.account.service.ProductService;
import com.onboarding.account.service.SupportNeedService;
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
 * Persona applications for FR-003 and FR-004: dev.patel (SCREENING, identity passed, nothing queued),
 * unavail.erin.walsh (SCREENING with a SCREENING_RUN item the sandbox keeps unavailable), elena.rossi (RC-1051),
 * farid.khan (RC-1042), grace.liu (RC-1057), henry.adeyemi (RC-1060). Idempotent.
 */
@Component
@SeedEnabled
@Order(60)
public class IdentityScreeningSeeder implements ApplicationRunner {

  private final ApplicantService applicants;
  private final ProductService products;
  private final ApplicationService applications;
  private final EligibilityService eligibility;
  private final SupportNeedService supportNeeds;
  private final AnalystService analysts;
  private final IdentityScreeningSeedService seed;

  public IdentityScreeningSeeder(ApplicantService applicants, ProductService products,
      ApplicationService applications, EligibilityService eligibility, SupportNeedService supportNeeds,
      AnalystService analysts, IdentityScreeningSeedService seed) {
    this.applicants = applicants;
    this.products = products;
    this.applications = applications;
    this.eligibility = eligibility;
    this.supportNeeds = supportNeeds;
    this.analysts = analysts;
    this.seed = seed;
  }

  @Override
  public void run(ApplicationArguments args) {
    UUID current = productId(CatalogueSeedService.CURRENT_ACCOUNT);
    UUID saver = productId(CatalogueSeedService.EASY_ACCESS_SAVER);
    UUID analyst = analysts.findIdByStaffReference("staff-analyst-001").orElseThrow();
    UUID patel = analysts.findIdByStaffReference("staff-analyst-002").orElseThrow();

    UUID dev = ready("dev.patel", "Dev", "Patel", current, "APP-48216");
    UUID erin = ready("unavail.erin.walsh", "Erin", "Walsh", saver, "APP-48217");
    UUID elena = ready("elena.rossi", "Elena", "Rossi", current, "APP-48218");
    UUID farid = ready("farid.khan", "Farid", "Khan", current, "APP-48219");
    UUID grace = ready("grace.liu", "Grace", "Liu", saver, "APP-48220");
    UUID henry = ready("henry.adeyemi", "Henry", "Adeyemi", saver, "APP-48221");

    seed.seedScreening(dev, false);
    seed.seedScreening(erin, true);
    seed.seedFailedIdentity(elena, "RC-1051", seed.daysFromNow(4), analyst);
    seed.seedPep(farid, "RC-1042", seed.daysFromNow(2), patel);
    seed.seedHighRisk(grace, "RC-1057", seed.daysFromNow(5));
    seed.seedVulnerability(henry, "RC-1060", seed.daysFromNow(6));
  }

  /** Starts the application, saves details and records the support needs the persona has consented to. */
  private UUID ready(String local, String given, String family, UUID productId, String reference) {
    String email = local + "@demo.local";
    UUID applicantId = applicants.findIdByEmail(email.toLowerCase(Locale.ROOT))
        .orElseThrow(() -> new IllegalStateException("Seed applicant missing: " + email));
    ApplicationResponse app = applications.startFor(applicantId, productId, reference);
    if (app.lifecycleState() == LifecycleState.STARTED) {
      CurrentUser user = new CurrentUser(applicantId, UUID.randomUUID(), email, "APPLICANT", applicantId,
          Set.of("APPLICANT"));
      eligibility.saveDetails(app.id(), user, details(given, family), "seed-" + local + "-details");
      for (SupportNeedCategory category : supportNeeds(local)) {
        supportNeeds.record(app.id(), user, new RecordSupportNeedRequest(category, note(category), true));
      }
    }
    return app.id();
  }

  private static List<SupportNeedCategory> supportNeeds(String local) {
    return switch (local) {
      case "elena.rossi" -> List.of(SupportNeedCategory.LARGE_PRINT, SupportNeedCategory.EXTRA_DECISION_TIME);
      case "henry.adeyemi" -> List.of(SupportNeedCategory.EXTRA_DECISION_TIME);
      default -> List.of();
    };
  }

  private static String note(SupportNeedCategory category) {
    return category == SupportNeedCategory.LARGE_PRINT ? "Documents in large print" : "Please allow extra time";
  }

  private UUID productId(String code) {
    ProductResponse found = products.list(null, null, 0, 50).items().stream()
        .filter(p -> p.productCode().equals(code)).findFirst()
        .orElseThrow(() -> new IllegalStateException("Seed product missing: " + code));
    return found.id();
  }

  private static SaveDetailsRequest details(String given, String family) {
    return new SaveDetailsRequest(null,
        List.of(new EligibilityAnswerInput("UK_RESIDENT_18_PLUS", "true"),
            new EligibilityAnswerInput("EXISTING_CUSTOMER", "false")),
        new PersonalDetailsInput(given, family, null, LocalDate.of(1988, 4, 9), "07700900200"),
        List.of(new AddressInput("5 Station Road", null, "Manchester", "Greater Manchester", "M1 2AB", "GB",
            LocalDate.of(2017, 5, 1), null, true)),
        new IncomeInput(3_800_000L, "GBP", "SALARY", "Salary paid monthly by my employer.", null),
        List.of(new DeclarationInput("OWN_BEHALF", "1.0", true), new DeclarationInput("UK_TAX_RESIDENT", "1.0", true),
            new DeclarationInput("INFORMATION_ACCURATE", "1.0", true)));
  }
}
