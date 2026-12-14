package com.onboarding.account.unit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.onboarding.account.dto.application.RecordSupportNeedRequest;
import com.onboarding.account.exception.ForbiddenException;
import com.onboarding.account.exception.ValidationException;
import com.onboarding.account.model.SupportNeedCategory;
import com.onboarding.account.repository.VulnerabilityMarkerRepository;
import com.onboarding.account.security.CurrentUser;
import com.onboarding.account.service.SupportNeedService;
import com.onboarding.account.support.ApiSupport;
import com.onboarding.account.support.ApiSupport.Registered;
import com.onboarding.account.support.IntegrationTest;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.web.client.TestRestTemplate;

@IntegrationTest
class SupportNeedServiceTest {

  @Autowired SupportNeedService service;
  @Autowired VulnerabilityMarkerRepository markers;
  @Autowired TestRestTemplate http;

  private CurrentUser owner(Registered r) {
    return new CurrentUser(UUID.randomUUID(), UUID.randomUUID(), r.email(), "APPLICANT", r.applicantId(),
        Set.of("APPLICANT"));
  }

  private Registered registered() {
    return ApiSupport.register(http, ApiSupport.productId(http, "EASY_ACCESS_SAVER"));
  }

  @Test
  void consentMustBeTrueAndNothingIsStoredWithout() {
    Registered r = registered();
    var request = new RecordSupportNeedRequest(SupportNeedCategory.LARGE_PRINT, "x", false);
    assertThatThrownBy(() -> service.record(r.applicationId(), owner(r), request))
        .isInstanceOfSatisfying(ValidationException.class,
            e -> assertThat(e.getErrors()).extracting("field").contains("consented"));
    assertThat(markers.findByApplicationIdAndRevokedAtIsNullOrderBySupportNeedCategoryAsc(r.applicationId()))
        .isEmpty();
  }

  @Test
  void oneMarkerPerCategoryAndARepeatReplacesTheNote() {
    Registered r = registered();
    var first = service.record(r.applicationId(), owner(r),
        new RecordSupportNeedRequest(SupportNeedCategory.EXTRA_DECISION_TIME, "first", true));
    var second = service.record(r.applicationId(), owner(r),
        new RecordSupportNeedRequest(SupportNeedCategory.EXTRA_DECISION_TIME, "second", true));
    service.record(r.applicationId(), owner(r), new RecordSupportNeedRequest(SupportNeedCategory.NAMED_CONTACT,
        null, true));

    assertThat(first.created()).isTrue();
    assertThat(second.created()).isFalse();
    assertThat(second.marker().id()).isEqualTo(first.marker().id());
    assertThat(second.marker().supportNeedNote()).isEqualTo("second");
    assertThat(markers.findByApplicationIdAndRevokedAtIsNullOrderBySupportNeedCategoryAsc(r.applicationId()))
        .hasSize(2);
  }

  @Test
  void recordingASupportNeedNeverChangesTheApplicationState() {
    Registered r = registered();
    service.record(r.applicationId(), owner(r), new RecordSupportNeedRequest(SupportNeedCategory.OTHER, "n", true));
    var application = ApiSupport.get(http, "/api/v1/applications/" + r.applicationId(), r.token()).getBody();
    assertThat(application.get("lifecycleState").asText()).isEqualTo("STARTED");
    assertThat(application.get("terminalAt")).isNull();
  }

  @Test
  void onlyTheOwningApplicantMayRecordOne() {
    Registered r = registered();
    Registered other = registered();
    var request = new RecordSupportNeedRequest(SupportNeedCategory.LARGE_PRINT, null, true);
    assertThatThrownBy(() -> service.record(r.applicationId(), owner(other), request))
        .isInstanceOf(ForbiddenException.class);
  }
}
