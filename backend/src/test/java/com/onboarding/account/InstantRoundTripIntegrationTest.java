package com.onboarding.account;

import static org.assertj.core.api.Assertions.assertThat;

import com.onboarding.account.model.AnalystRoleAssignment;
import com.onboarding.account.model.Applicant;
import com.onboarding.account.model.OnboardingAnalyst;
import com.onboarding.account.model.OnboardingRole;
import com.onboarding.account.repository.AnalystRoleAssignmentRepository;
import com.onboarding.account.repository.ApplicantRepository;
import com.onboarding.account.repository.OnboardingAnalystRepository;
import com.onboarding.account.support.IntegrationTest;
import com.onboarding.account.support.TestData;
import jakarta.persistence.EntityManager;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;

/** Proves UUID, Instant (epoch ms on SQLite) and LocalDate survive write, read, compare and ORDER BY. */
@IntegrationTest
@Transactional
class InstantRoundTripIntegrationTest {

  @Autowired AnalystRoleAssignmentRepository assignments;
  @Autowired OnboardingAnalystRepository analysts;
  @Autowired ApplicantRepository applicants;
  @Autowired EntityManager em;

  @Test
  void instantsAndUuidsRoundTripAndSort() {
    OnboardingAnalyst analyst = analysts.saveAndFlush(TestData.analyst());
    Instant t1 = Instant.parse("2026-01-01T10:00:00.123Z");
    Instant t2 = Instant.parse("2026-01-02T09:00:00Z");
    UUID second = UUID.randomUUID();
    UUID first = UUID.randomUUID();
    assignments.saveAndFlush(new AnalystRoleAssignment(second, analyst.getId(), OnboardingRole.ONBOARDING_ANALYST, t2, null));
    assignments.saveAndFlush(new AnalystRoleAssignment(first, analyst.getId(), OnboardingRole.ONBOARDING_ANALYST, t1, t2));
    em.clear();

    AnalystRoleAssignment read = assignments.findById(first).orElseThrow();
    assertThat(read.getEffectiveFrom()).isEqualTo(t1);
    assertThat(read.getEffectiveTo()).isEqualTo(t2);
    assertThat(read.getCreatedAt()).isNotNull();
    assertThat(read.getVersion()).isZero();

    List<AnalystRoleAssignment> ordered = em.createQuery(
        "select a from AnalystRoleAssignment a where a.analystId = :id order by a.effectiveFrom asc",
        AnalystRoleAssignment.class).setParameter("id", analyst.getId()).getResultList();
    assertThat(ordered).extracting(AnalystRoleAssignment::getId).containsExactly(first, second);

    List<AnalystRoleAssignment> active = assignments.findActive(analyst.getId(), Instant.parse("2026-01-02T12:00:00Z"));
    assertThat(active).extracting(AnalystRoleAssignment::getId).containsExactly(second);
  }

  @Test
  void localDateRoundTrips() {
    Applicant a = TestData.applicant();
    a.updateDetails("Test", "Person", null, LocalDate.of(1990, 5, 17), "+440000000001", "tester");
    UUID id = applicants.saveAndFlush(a).getId();
    em.clear();
    Applicant read = applicants.findById(id).orElseThrow();
    assertThat(read.getDateOfBirth()).isEqualTo(LocalDate.of(1990, 5, 17));
    assertThat(read.getUpdatedBy()).isEqualTo("tester");
  }
}
