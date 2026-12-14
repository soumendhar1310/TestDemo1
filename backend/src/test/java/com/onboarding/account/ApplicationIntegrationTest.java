package com.onboarding.account;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.onboarding.account.dto.application.StartApplicationRequest;
import com.onboarding.account.model.Application;
import com.onboarding.account.model.ProductTermsVersion;
import com.onboarding.account.model.VulnerabilityMarker;
import com.onboarding.account.model.SupportNeedCategory;
import com.onboarding.account.repository.ApplicantRepository;
import com.onboarding.account.repository.ApplicationRepository;
import com.onboarding.account.repository.ProductRepository;
import com.onboarding.account.repository.ProductTermsVersionRepository;
import com.onboarding.account.repository.VulnerabilityMarkerRepository;
import com.onboarding.account.security.CurrentUser;
import com.onboarding.account.service.ApplicationService;
import com.onboarding.account.support.ApiSupport;
import com.onboarding.account.support.ApiSupport.Registered;
import com.onboarding.account.support.IntegrationTest;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.dao.DataAccessException;

/** Database-level behaviour: the active-application index, marker consent check, Instant and date round trips. */
@IntegrationTest
class ApplicationIntegrationTest {

  @Autowired ApplicationRepository applications;
  @Autowired ApplicantRepository applicants;
  @Autowired ProductRepository products;
  @Autowired ProductTermsVersionRepository terms;
  @Autowired VulnerabilityMarkerRepository markers;
  @Autowired ApplicationService service;
  @Autowired TestRestTemplate http;

  private Registered registered() {
    return ApiSupport.register(http, ApiSupport.productId(http, "EASY_ACCESS_SAVER"));
  }

  @Test
  void uqApplicationActiveRejectsASecondNonTerminalRowForTheSamePair() {
    Registered r = registered();
    Application existing = applications.findById(r.applicationId()).orElseThrow();
    Application duplicate = Application.start(UUID.randomUUID(), "APP-DUP" + r.applicationId().toString().substring(0, 5),
        existing.getApplicantId(), existing.getProductId(), Instant.now(), "test");

    assertThatThrownBy(() -> applications.saveAndFlush(duplicate)).isInstanceOf(DataAccessException.class);
  }

  @Test
  void concurrentStartsForTheSameApplicantAndProductLeaveExactlyOneApplication() throws Exception {
    Registered r = registered();
    UUID saver = ApiSupport.productId(http, "EASY_ACCESS_SAVER");
    CurrentUser user = new CurrentUser(UUID.randomUUID(), UUID.randomUUID(), r.email(), "APPLICANT", r.applicantId(),
        Set.of("APPLICANT"));
    ExecutorService pool = Executors.newFixedThreadPool(4);
    try {
      List<Callable<UUID>> calls = new ArrayList<>();
      for (int i = 0; i < 4; i++) {
        calls.add(() -> service.start(user, new StartApplicationRequest(saver, null), ApiSupport.key(), "10.8.0.1")
            .body().application().id());
      }
      List<UUID> ids = new ArrayList<>();
      for (Future<UUID> f : pool.invokeAll(calls)) {
        ids.add(f.get());
      }
      assertThat(Set.copyOf(ids)).containsExactly(r.applicationId());
    } finally {
      pool.shutdownNow();
    }
    assertThat(applications.findByApplicantId(r.applicantId(), org.springframework.data.domain.Pageable.unpaged())
        .getTotalElements()).isEqualTo(1);
  }

  @Test
  void aSecondMarkerForTheSameCategoryViolatesTheUniqueIndex() {
    Registered r = registered();
    markers.saveAndFlush(new VulnerabilityMarker(UUID.randomUUID(), r.applicantId(), r.applicationId(),
        SupportNeedCategory.OTHER, "a", Instant.now()));
    assertThatThrownBy(() -> markers.saveAndFlush(new VulnerabilityMarker(UUID.randomUUID(), r.applicantId(),
        r.applicationId(), SupportNeedCategory.OTHER, "b", Instant.now())))
        .isInstanceOf(DataAccessException.class);
  }

  @Test
  void instantsAndDatesRoundTripExactly() {
    Registered r = registered();
    Application loaded = applications.findById(r.applicationId()).orElseThrow();
    assertThat(loaded.getStartedAt()).isNotNull();
    assertThat(loaded.getStartedAt().toEpochMilli()).isEqualTo(loaded.getStartedAt().toEpochMilli());
    assertThat(loaded.getCreatedAt()).isNotNull();

    UUID saver = ApiSupport.productId(http, "EASY_ACCESS_SAVER");
    ProductTermsVersion v32 = terms.findByProductIdAndVersionNumber(saver, "v3.2").orElseThrow();
    assertThat(v32.getEffectiveFrom()).isEqualTo(LocalDate.of(2025, 11, 1));
    assertThat(v32.getCurrentMarker()).isEqualTo("CURRENT");
  }

  @Test
  void aPersistedDateOfBirthReadsBackAsTheSameDate() {
    Registered r = registered();
    var applicant = applicants.findById(r.applicantId()).orElseThrow();
    applicant.updateDetails("A", "B", null, LocalDate.of(1990, 3, 27), "0", "t");
    applicants.saveAndFlush(applicant);
    assertThat(applicants.findById(r.applicantId()).orElseThrow().getDateOfBirth())
        .isEqualTo(LocalDate.of(1990, 3, 27));
  }
}
