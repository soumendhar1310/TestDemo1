package com.onboarding.account.unit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.onboarding.account.adapter.RulesEnginePort;
import com.onboarding.account.adapter.SandboxRulesEngineAdapter;
import com.onboarding.account.dto.application.SaveDetailsRequest;
import com.onboarding.account.exception.ApiException;
import com.onboarding.account.exception.DependencyUnavailableException;
import com.onboarding.account.exception.ValidationException;
import com.onboarding.account.model.LifecycleState;
import com.onboarding.account.model.ProductType;
import com.onboarding.account.repository.ApplicationRepository;
import com.onboarding.account.repository.EligibilityAssessmentRepository;
import com.onboarding.account.security.CurrentUser;
import com.onboarding.account.service.EligibilityService;
import com.onboarding.account.service.PolicyService;
import com.onboarding.account.service.RulesEngineClient;
import com.onboarding.account.support.ApiSupport;
import com.onboarding.account.support.ApiSupport.Registered;
import com.onboarding.account.support.IntegrationTest;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.web.client.TestRestTemplate;

@IntegrationTest
class EligibilityServiceTest {

  @Autowired EligibilityService service;
  @Autowired ApplicationRepository applications;
  @Autowired EligibilityAssessmentRepository assessments;
  @Autowired PolicyService policies;
  @Autowired ObjectMapper json;
  @Autowired TestRestTemplate http;

  private Registered registered() {
    return ApiSupport.register(http, ApiSupport.productId(http, "EASY_ACCESS_SAVER"));
  }

  private CurrentUser owner(Registered r) {
    return new CurrentUser(UUID.randomUUID(), UUID.randomUUID(), r.email(), "APPLICANT", r.applicantId(),
        Set.of("APPLICANT"));
  }

  private SaveDetailsRequest request(Map<String, Object> body) {
    return json.convertValue(body, SaveDetailsRequest.class);
  }

  private LifecycleState state(Registered r) {
    return applications.findById(r.applicationId()).orElseThrow().getLifecycleState();
  }

  @Test
  void validDetailsRecordAnAssessmentAndMoveToDetailsCaptured() {
    Registered r = registered();
    var outcome = service.saveDetails(r.applicationId(), owner(r), request(ApiSupport.validDetails()), ApiSupport.key());

    assertThat(outcome.body().application().lifecycleState()).isEqualTo(LifecycleState.DETAILS_CAPTURED);
    assertThat(outcome.body().eligibility().isEligible()).isTrue();
    assertThat(outcome.body().eligibility().rulesetVersionLabel()).isNotBlank();
    assertThat(state(r)).isEqualTo(LifecycleState.DETAILS_CAPTURED);
  }

  @Test
  void notUkResidentIsRecordedAsIneligibleWithoutDeclining() {
    Registered r = registered();
    Map<String, Object> body = ApiSupport.validDetails();
    body.put("eligibilityAnswers", List.of(Map.of("questionCode", "UK_RESIDENT_18_PLUS", "answer", "false"),
        Map.of("questionCode", "EXISTING_CUSTOMER", "answer", "false")));

    var outcome = service.saveDetails(r.applicationId(), owner(r), request(body), ApiSupport.key());

    assertThat(outcome.body().eligibility().isEligible()).isFalse();
    assertThat(outcome.body().eligibility().outcomeReasonCode()).isEqualTo("NOT_UK_RESIDENT_18_PLUS");
    assertThat(state(r)).isEqualTo(LifecycleState.DETAILS_CAPTURED);
    assertThat(assessments.countByApplicationId(r.applicationId())).isEqualTo(1);
  }

  @Test
  void invalidDetailsNameEachFieldAndLeaveTheStateUnchanged() {
    Registered r = registered();
    Map<String, Object> body = ApiSupport.validDetails();
    body.put("addresses", List.of(Map.of("addressLine1", "1 High Street", "townCity", "Leeds", "postcode", "NOPE",
        "countryCode", "GB", "residentFrom", "2018-01-01", "isCurrent", true)));
    body.put("declarations", List.of(ApiSupport.declaration("OWN_BEHALF")));

    assertThatThrownBy(() -> service.saveDetails(r.applicationId(), owner(r), request(body), ApiSupport.key()))
        .isInstanceOfSatisfying(ValidationException.class, e -> assertThat(e.getErrors()).extracting("field")
            .contains("addresses[0].postcode", "declarations.UK_TAX_RESIDENT", "declarations.INFORMATION_ACCURATE"));
    assertThat(state(r)).isEqualTo(LifecycleState.STARTED);
    assertThat(assessments.countByApplicationId(r.applicationId())).isZero();
  }

  @Test
  void aMissingRequiredAnswerAndAShortAddressHistoryAreReported() {
    Registered r = registered();
    Map<String, Object> body = ApiSupport.validDetails();
    body.put("eligibilityAnswers", List.of(Map.of("questionCode", "EXISTING_CUSTOMER", "answer", "false")));
    body.put("addresses", List.of(Map.of("addressLine1", "1 High Street", "townCity", "Leeds", "postcode", "LS1 4AP",
        "countryCode", "GB", "residentFrom", java.time.LocalDate.now().minusMonths(6).toString(),
        "isCurrent", true)));

    assertThatThrownBy(() -> service.saveDetails(r.applicationId(), owner(r), request(body), ApiSupport.key()))
        .isInstanceOfSatisfying(ValidationException.class, e -> assertThat(e.getErrors()).extracting("field")
            .contains("eligibilityAnswers.UK_RESIDENT_18_PLUS", "addresses"));
  }

  @Test
  void resavingKeepsOneCurrentAssessmentAndTheHistory() {
    Registered r = registered();
    service.saveDetails(r.applicationId(), owner(r), request(ApiSupport.validDetails()), ApiSupport.key());
    service.saveDetails(r.applicationId(), owner(r), request(ApiSupport.validDetails()), ApiSupport.key());

    assertThat(assessments.countByApplicationId(r.applicationId())).isEqualTo(2);
    assertThat(assessments.findByApplicationIdAndCurrentMarker(r.applicationId(), "CURRENT")).isPresent();
    assertThat(state(r)).isEqualTo(LifecycleState.DETAILS_CAPTURED);
  }

  @Test
  void aStaleApplicationVersionIsAConflict() {
    Registered r = registered();
    Map<String, Object> body = ApiSupport.validDetails();
    body.put("applicationVersion", r.version() + 5);
    assertThatThrownBy(() -> service.saveDetails(r.applicationId(), owner(r), request(body), ApiSupport.key()))
        .isInstanceOfSatisfying(ApiException.class, e -> {
          assertThat(e.getStatus()).isEqualTo(409);
          assertThat(e.getCode()).isEqualTo("OPTIMISTIC_LOCK_CONFLICT");
        });
  }

  @Test
  void anEngineThatAnswersTooSlowlyIs503AndTheTimeoutComesFromPolicy() {
    RulesEnginePort slow = new RulesEnginePort() {
      @Override
      public Requirements requirements(ProductType type, String label) {
        sleep();
        return new SandboxRulesEngineAdapter().requirements(type, label);
      }

      @Override
      public AssessmentResult assess(AssessmentRequest request) {
        sleep();
        return new AssessmentResult(true, true, null, null);
      }

      private void sleep() {
        try {
          Thread.sleep(10_000);
        } catch (InterruptedException e) {
          Thread.currentThread().interrupt();
        }
      }
    };
    RulesEngineClient client = new RulesEngineClient(policies);
    assertThat(policies.getInt(PolicyService.RULES_ENGINE_TIMEOUT_MS)).isPositive();
    long started = System.nanoTime();
    assertThatThrownBy(() -> client.assess(slow, new RulesEnginePort.AssessmentRequest(UUID.randomUUID(),
        ProductType.SAVINGS, "x", new HashMap<>()))).isInstanceOfSatisfying(DependencyUnavailableException.class,
            e -> assertThat(e.getStatus()).isEqualTo(503));
    assertThat((System.nanoTime() - started) / 1_000_000).isLessThan(8_000);
  }
}
