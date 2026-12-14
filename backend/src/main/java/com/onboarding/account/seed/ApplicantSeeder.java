package com.onboarding.account.seed;

import com.onboarding.account.config.AppProperties;
import com.onboarding.account.service.ApplicantService;
import com.onboarding.account.service.UserAccountService;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/**
 * Seeds the applicant and sign-in rows for every demo persona. The first persona's email comes from
 * APP_SEED_EMAIL; all share APP_SEED_PASSWORD. Applications are attached by later tasks. Idempotent.
 */
@Component
@SeedEnabled
@Order(40)
public class ApplicantSeeder implements ApplicationRunner {

  record Persona(String emailLocalPart, String givenName, String familyName) {}

  static final List<Persona> PERSONAS = List.of(
      new Persona("ben.carter", "Ben", "Carter"),
      new Persona("chloe.evans", "Chloe", "Evans"),
      new Persona("dev.patel", "Dev", "Patel"),
      new Persona("unavail.erin.walsh", "Erin", "Walsh"),
      new Persona("elena.rossi", "Elena", "Rossi"),
      new Persona("farid.khan", "Farid", "Khan"),
      new Persona("grace.liu", "Grace", "Liu"),
      new Persona("henry.adeyemi", "Henry", "Adeyemi"),
      new Persona("iris.novak", "Iris", "Novak"),
      new Persona("jonas.weber", "Jonas", "Weber"),
      new Persona("kira.tan", "Kira", "Tan"));

  private final ApplicantService applicants;
  private final UserAccountService accounts;
  private final AppProperties properties;

  public ApplicantSeeder(ApplicantService applicants, UserAccountService accounts, AppProperties properties) {
    this.applicants = applicants;
    this.accounts = accounts;
    this.properties = properties;
  }

  @Override
  public void run(ApplicationArguments args) {
    AppProperties.Seed seed = properties.seed();
    seedApplicant(seed.email(), "Amara", "Okafor", seed.password());
    for (Persona p : PERSONAS) {
      seedApplicant(p.emailLocalPart() + "@demo.local", p.givenName(), p.familyName(), seed.password());
    }
  }

  private void seedApplicant(String email, String givenName, String familyName, String password) {
    String login = email.trim().toLowerCase(Locale.ROOT);
    UUID applicantId = applicants.findIdByEmail(login).orElseGet(() -> applicants.create(givenName, familyName, login, null));
    if (!accounts.loginExists(login)) {
      accounts.createApplicantLogin(login, applicantId, password);
    }
  }
}
