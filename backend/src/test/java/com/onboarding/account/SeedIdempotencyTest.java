package com.onboarding.account;

import static org.assertj.core.api.Assertions.assertThat;

import com.onboarding.account.repository.ApplicantRepository;
import com.onboarding.account.repository.OnboardingAnalystRepository;
import com.onboarding.account.repository.PolicySettingRepository;
import com.onboarding.account.repository.UserCredentialRepository;
import com.onboarding.account.model.ApprovalStatus;
import com.onboarding.account.seed.AnalystSeeder;
import com.onboarding.account.seed.ApplicantSeeder;
import com.onboarding.account.seed.PolicyDevSeeder;
import com.onboarding.account.seed.RoleSeeder;
import com.onboarding.account.support.IntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.DefaultApplicationArguments;

@IntegrationTest
class SeedIdempotencyTest {

  @Autowired RoleSeeder roles;
  @Autowired PolicyDevSeeder policies;
  @Autowired AnalystSeeder analystSeeder;
  @Autowired ApplicantSeeder applicantSeeder;
  @Autowired com.onboarding.account.seed.CatalogueSeeder catalogueSeeder;
  @Autowired com.onboarding.account.seed.ApplicationSeeder applicationSeeder;
  @Autowired com.onboarding.account.repository.ProductRepository productRepository;
  @Autowired com.onboarding.account.repository.ApplicationRepository applicationRepository;
  @Autowired UserCredentialRepository credentials;
  @Autowired ApplicantRepository applicants;
  @Autowired OnboardingAnalystRepository analysts;
  @Autowired PolicySettingRepository policyRepository;

  @Test
  void runningTheSeedAgainChangesNothing() {
    long credentialCount = credentials.count();
    long applicantCount = applicants.count();
    long analystCount = analysts.count();
    long productCount = productRepository.count();
    long applicationCount = applicationRepository.count();

    var args = new DefaultApplicationArguments();
    roles.run(args);
    policies.run(args);
    analystSeeder.run(args);
    applicantSeeder.run(args);
    catalogueSeeder.run(args);
    applicationSeeder.run(args);

    assertThat(credentials.count()).isEqualTo(credentialCount);
    assertThat(applicants.count()).isEqualTo(applicantCount);
    assertThat(analysts.count()).isEqualTo(analystCount);
    assertThat(analysts.count()).isEqualTo(2);
    assertThat(productRepository.count()).isEqualTo(productCount);
    assertThat(applicationRepository.count()).isEqualTo(applicationCount);
    // other feature tests register extra applicants in the shared database, so assert the seeded personas exist
    assertThat(applicants.findByEmail("amara.okafor@demo.local")).isPresent();
    assertThat(applicants.findByEmail("kira.tan@demo.local")).isPresent();
    assertThat(credentials.findByLoginName("analyst@demo.local")).isPresent();
  }

  @Test
  void pendingPolicyValuesAreWrittenAsMarkedAssumptions() {
    var p = policyRepository.findById("referral.decision_target.hours").orElseThrow();
    assertThat(p.getValueText()).isEqualTo("72");
    assertThat(p.getApprovalStatus()).isEqualTo(ApprovalStatus.ASSUMPTION);
    // never overwritten: a source-stated value stays source-stated
    assertThat(policyRepository.findById("auth.bcrypt.min_strength").orElseThrow().getApprovalStatus())
        .isEqualTo(ApprovalStatus.SOURCE_STATED);
  }
}
