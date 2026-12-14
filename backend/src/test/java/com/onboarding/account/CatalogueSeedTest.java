package com.onboarding.account;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import com.onboarding.account.model.ApplicationEvent;
import com.onboarding.account.model.EventName;
import com.onboarding.account.model.LifecycleState;
import com.onboarding.account.model.SupportNeedCategory;
import com.onboarding.account.repository.ApplicationEventRepository;
import com.onboarding.account.repository.ApplicationRepository;
import com.onboarding.account.repository.ApplicantRepository;
import com.onboarding.account.repository.DisclosureVersionRepository;
import com.onboarding.account.repository.ProductTermsDisclosureRepository;
import com.onboarding.account.repository.ProductTermsVersionRepository;
import com.onboarding.account.repository.RulesetVersionRepository;
import com.onboarding.account.support.ApiSupport;
import com.onboarding.account.support.AuthTestSupport;
import com.onboarding.account.support.IntegrationTest;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.data.domain.Pageable;

/** What the seed leaves for each persona screen (wireframes 1 and 2). */
@IntegrationTest
class CatalogueSeedTest {

  @Autowired TestRestTemplate http;
  @Autowired ApplicationRepository applications;
  @Autowired ApplicantRepository applicants;
  @Autowired ApplicationEventRepository events;
  @Autowired RulesetVersionRepository rulesets;
  @Autowired ProductTermsVersionRepository terms;
  @Autowired DisclosureVersionRepository disclosures;
  @Autowired ProductTermsDisclosureRepository links;

  private JsonNode myApplication(String persona) {
    String token = AuthTestSupport.login(http, AuthTestSupport.applicant(persona));
    JsonNode items = ApiSupport.get(http, "/api/v1/applications", token).getBody().get("items");
    assertThat(items).hasSize(1);
    return items.get(0);
  }

  @Test
  void amaraHasAStartedCurrentAccountApplicationForTheResumeCard() {
    JsonNode app = myApplication("amara.okafor");
    assertThat(app.get("applicationReference").asText()).isEqualTo("APP-48213");
    assertThat(app.get("lifecycleState").asText()).isEqualTo("STARTED");
    assertThat(app.get("productId").asText()).isEqualTo(
        ApiSupport.productId(http, "EVERYDAY_CURRENT").toString());
  }

  @Test
  void benHasAStartedSaverApplicationReadyForDetails() {
    JsonNode app = myApplication("ben.carter");
    assertThat(app.get("lifecycleState").asText()).isEqualTo("STARTED");
    assertThat(app.get("productId").asText()).isEqualTo(ApiSupport.productId(http, "EASY_ACCESS_SAVER").toString());
  }

  @Test
  void chloeIsAlreadyCapturedWithAddressIncomeDeclarationsAndConsentedMarkers() {
    JsonNode app = myApplication("chloe.evans");
    assertThat(app.get("lifecycleState").asText()).isEqualTo("DETAILS_CAPTURED");
    String token = AuthTestSupport.login(http, AuthTestSupport.applicant("chloe.evans"));
    JsonNode details = ApiSupport.get(http, "/api/v1/applications/" + app.get("id").asText() + "/details", token)
        .getBody();

    assertThat(details.get("addresses")).hasSize(1);
    assertThat(details.get("income").get("sourceOfFundsCategory").asText()).isEqualTo("SALARY");
    assertThat(details.get("declarations")).hasSize(3);
    assertThat(details.get("eligibility").get("isEligible").asBoolean()).isTrue();
    List<String> categories = details.get("supportNeeds").findValuesAsText("supportNeedCategory");
    assertThat(categories).containsExactlyInAnyOrder(SupportNeedCategory.LARGE_PRINT.name(),
        SupportNeedCategory.EXTRA_DECISION_TIME.name());
    assertThat(details.get("supportNeeds").findValues("consented")).allMatch(JsonNode::asBoolean);
  }

  @Test
  void eachStartedApplicationHasExactlyOneApplicationStartedEvent() {
    for (String persona : List.of("amara.okafor", "ben.carter", "chloe.evans")) {
      UUID id = UUID.fromString(myApplication(persona).get("id").asText());
      List<ApplicationEvent> started = events.findByApplicationIdOrderByIdAsc(id).stream()
          .filter(e -> e.getEventName() == EventName.APPLICATION_STARTED).toList();
      assertThat(started).as(persona).hasSize(1);
    }
  }

  @Test
  void everySeededPersonaNowHasOneApplication() {
    UUID iris = applicants.findByEmail("iris.novak@demo.local").orElseThrow().getId();
    assertThat(applications.findByApplicantId(iris, Pageable.unpaged()).getTotalElements()).isEqualTo(1);
  }

  @Test
  void theSaverHasCurrentTermsV32WithThreeConsumerDutyDisclosuresAndKeyFacts() {
    UUID saver = ApiSupport.productId(http, "EASY_ACCESS_SAVER");
    var v32 = terms.findByProductIdAndVersionNumber(saver, "v3.2").orElseThrow();
    assertThat(v32.getEffectiveFrom()).isEqualTo(LocalDate.of(2025, 11, 1));
    assertThat(v32.getTermsStatus().name()).isEqualTo("CURRENT");
    var linked = links.findByTermsVersionIdOrderByDisplayOrderAsc(v32.getId());
    assertThat(linked).hasSize(4);
    List<String> kinds = linked.stream()
        .map(l -> disclosures.findById(l.getDisclosureVersionId()).orElseThrow().getDisclosureKind().name()).toList();
    assertThat(kinds.stream().filter("CONSUMER_DUTY"::equals).count()).isEqualTo(3);
    assertThat(kinds).contains("PRODUCT_INFORMATION");
    assertThat(linked).allMatch(l -> l.isRequired());
  }

  @Test
  void oneActiveEligibilityRulesetExists() {
    assertThat(rulesets.findByRuleDomainAndActiveTrueOrderByEffectiveFromDesc(
        com.onboarding.account.model.RuleDomain.ELIGIBILITY)).hasSize(1);
    assertThat(LifecycleState.valueOf("DETAILS_CAPTURED")).isNotNull();
  }
}
