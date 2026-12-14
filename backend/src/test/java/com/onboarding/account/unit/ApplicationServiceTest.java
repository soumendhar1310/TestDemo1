package com.onboarding.account.unit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.onboarding.account.dto.application.ApplicationPageRequest;
import com.onboarding.account.dto.application.StartApplicationRequest;
import com.onboarding.account.dto.application.RegistrationInput;
import com.onboarding.account.exception.ApiException;
import com.onboarding.account.exception.ForbiddenException;
import com.onboarding.account.exception.UnauthenticatedException;
import com.onboarding.account.model.EventName;
import com.onboarding.account.repository.ApplicationEventRepository;
import com.onboarding.account.repository.ApplicationRepository;
import com.onboarding.account.repository.WorkItemRepository;
import com.onboarding.account.security.CurrentUser;
import com.onboarding.account.service.ApplicationService;
import com.onboarding.account.support.ApiSupport;
import com.onboarding.account.support.IntegrationTest;
import com.onboarding.account.util.TokenHasher;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.web.client.TestRestTemplate;

@IntegrationTest
class ApplicationServiceTest {

  @Autowired ApplicationService service;
  @Autowired ApplicationRepository applications;
  @Autowired ApplicationEventRepository events;
  @Autowired WorkItemRepository workItems;
  @Autowired TestRestTemplate http;

  private UUID saver() {
    return ApiSupport.productId(http, "EASY_ACCESS_SAVER");
  }

  private StartApplicationRequest registration(String email) {
    return new StartApplicationRequest(saver(), new RegistrationInput("Ada", "Lovelace", email, ApiSupport.PASSWORD));
  }

  private CurrentUser applicant(UUID applicantId) {
    return new CurrentUser(UUID.randomUUID(), UUID.randomUUID(), "x", "APPLICANT", applicantId, Set.of("APPLICANT"));
  }

  @Test
  void startWithRegistrationCreatesApplicantApplicationEventAndPublishItem() {
    var outcome = service.start(null, registration(ApiSupport.uniqueEmail()), ApiSupport.key(), "10.9.0.1");

    assertThat(outcome.created()).isTrue();
    assertThat(outcome.body().restored()).isFalse();
    assertThat(outcome.body().session().token()).isNotBlank();
    UUID id = outcome.body().application().id();
    assertThat(events.findByApplicationIdOrderByIdAsc(id)).extracting("eventName")
        .containsExactly(EventName.APPLICATION_STARTED);
    assertThat(workItems.findAll()).anyMatch(w -> w.getApplicationId().equals(id));
  }

  @Test
  void onlyTheHashOfTheResumptionTokenIsStored() {
    var body = service.start(null, registration(ApiSupport.uniqueEmail()), ApiSupport.key(), "10.9.0.2").body();
    String stored = applications.findById(body.application().id()).orElseThrow().getResumptionTokenHash();

    assertThat(body.resumptionToken()).hasSizeGreaterThan(30);
    assertThat(stored).isEqualTo(TokenHasher.sha256Hex(body.resumptionToken())).hasSize(64)
        .isNotEqualTo(body.resumptionToken());
  }

  @Test
  void aSecondStartForTheSameProductRestoresAndNeverDuplicates() {
    var first = service.start(null, registration(ApiSupport.uniqueEmail()), ApiSupport.key(), "10.9.0.3").body();
    var user = applicant(first.application().applicantId());
    var again = service.start(user, new StartApplicationRequest(saver(), null), ApiSupport.key(), "10.9.0.3");

    assertThat(again.created()).isFalse();
    assertThat(again.body().restored()).isTrue();
    assertThat(again.body().application().id()).isEqualTo(first.application().id());
    assertThat(again.body().resumptionToken()).isNotEqualTo(first.resumptionToken());
    assertThat(applications.findByApplicantId(first.application().applicantId(),
        org.springframework.data.domain.Pageable.unpaged()).getTotalElements()).isEqualTo(1);
  }

  @Test
  void theSameKeyAndRequestReplaysTheSameApplication() {
    String email = ApiSupport.uniqueEmail();
    String key = ApiSupport.key();
    var first = service.start(null, registration(email), key, "10.9.0.4");
    var replay = service.start(null, registration(email), key, "10.9.0.4");

    assertThat(replay.replayed()).isTrue();
    assertThat(replay.created()).isFalse();
    assertThat(replay.body().application().id()).isEqualTo(first.body().application().id());
  }

  @Test
  void theSameKeyWithADifferentRequestIsRejected() {
    String email = ApiSupport.uniqueEmail();
    String key = ApiSupport.key();
    service.start(null, registration(email), key, "10.9.0.5");
    UUID otherProduct = ApiSupport.productId(http, "EVERYDAY_CURRENT");
    var different = new StartApplicationRequest(otherProduct,
        new RegistrationInput("Ada", "Lovelace", email, ApiSupport.PASSWORD));
    assertThatThrownBy(() -> service.start(null, different, key, "10.9.0.5"))
        .isInstanceOfSatisfying(ApiException.class, e -> assertThat(e.getCode()).isEqualTo("IDEMPOTENCY_KEY_REUSED"));
  }

  @Test
  void anExistingEmailWithRegistrationIsADuplicateApplicant() {
    String email = ApiSupport.uniqueEmail();
    service.start(null, registration(email), ApiSupport.key(), "10.9.0.6");
    assertThatThrownBy(() -> service.start(null, registration(email), ApiSupport.key(), "10.9.0.6"))
        .isInstanceOfSatisfying(ApiException.class, e -> {
          assertThat(e.getStatus()).isEqualTo(409);
          assertThat(e.getCode()).isEqualTo("DUPLICATE_APPLICANT");
        });
  }

  @Test
  void anonymousWithoutRegistrationIsUnauthenticatedAndAnalystsCannotStart() {
    assertThatThrownBy(() -> service.start(null, new StartApplicationRequest(saver(), null), ApiSupport.key(), "a"))
        .isInstanceOf(UnauthenticatedException.class);
    var analyst = new CurrentUser(UUID.randomUUID(), UUID.randomUUID(), "a", "ANALYST", UUID.randomUUID(),
        Set.of("ONBOARDING_ANALYST"));
    assertThatThrownBy(() -> service.start(analyst, new StartApplicationRequest(saver(), null), ApiSupport.key(), "a"))
        .isInstanceOf(ForbiddenException.class);
  }

  @Test
  void anUnknownProductIsNotFound() {
    assertThatThrownBy(() -> service.start(null, new StartApplicationRequest(UUID.randomUUID(),
        new RegistrationInput("A", "B", ApiSupport.uniqueEmail(), ApiSupport.PASSWORD)), ApiSupport.key(), "a"))
        .isInstanceOfSatisfying(ApiException.class, e -> assertThat(e.getStatus()).isEqualTo(404));
  }

  @Test
  void resumeRotatesTheTokenAndIssuesASessionAndTheOldTokenStopsWorking() {
    var first = service.start(null, registration(ApiSupport.uniqueEmail()), ApiSupport.key(), "10.9.0.7").body();
    var resumed = service.resume(first.resumptionToken(), "10.9.0.8");

    assertThat(resumed.restored()).isTrue();
    assertThat(resumed.session().token()).isNotBlank();
    assertThat(resumed.application().id()).isEqualTo(first.application().id());
    assertThat(resumed.resumptionToken()).isNotEqualTo(first.resumptionToken());
    assertThatThrownBy(() -> service.resume(first.resumptionToken(), "10.9.0.9"))
        .isInstanceOfSatisfying(ApiException.class, e -> {
          assertThat(e.getStatus()).isEqualTo(401);
          assertThat(e.getCode()).isEqualTo("RESUMPTION_TOKEN_INVALID");
        });
  }

  @Test
  void analystsMayListOnlyByIds() {
    var analyst = new CurrentUser(UUID.randomUUID(), UUID.randomUUID(), "a", "ANALYST", UUID.randomUUID(),
        Set.of("ONBOARDING_ANALYST"));
    assertThatThrownBy(() -> service.list(analyst, new ApplicationPageRequest(null, null, null, null)))
        .isInstanceOf(ForbiddenException.class);
    var first = service.start(null, registration(ApiSupport.uniqueEmail()), ApiSupport.key(), "10.9.0.10").body();
    var page = service.list(analyst, new ApplicationPageRequest(null, List.of(first.application().id(),
        UUID.randomUUID()), null, null));
    assertThat(page.items()).extracting("id").containsExactly(first.application().id());
    assertThat(page.totalCount()).isEqualTo(1);
  }

  @Test
  void anApplicantListsOnlyTheirOwnApplications() {
    var a = service.start(null, registration(ApiSupport.uniqueEmail()), ApiSupport.key(), "10.9.0.11").body();
    var b = service.start(null, registration(ApiSupport.uniqueEmail()), ApiSupport.key(), "10.9.0.12").body();
    var page = service.list(applicant(a.application().applicantId()), new ApplicationPageRequest(null,
        List.of(a.application().id(), b.application().id()), null, null));
    assertThat(page.items()).extracting("id").containsExactly(a.application().id());
  }
}
