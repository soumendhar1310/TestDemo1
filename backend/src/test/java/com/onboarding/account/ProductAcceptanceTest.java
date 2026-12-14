package com.onboarding.account;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import com.onboarding.account.support.ApiSupport;
import com.onboarding.account.support.IntegrationTest;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.ResponseEntity;

/** FR-001: the public catalogue shows rate and access terms before an application starts. */
@IntegrationTest
class ProductAcceptanceTest {

  @Autowired TestRestTemplate http;

  @Test
  void theCatalogueIsPublicAndShowsRateAndAccessTerms() {
    ResponseEntity<JsonNode> response = ApiSupport.get(http, "/api/v1/products", null);

    assertThat(response.getStatusCode().value()).isEqualTo(200);
    JsonNode body = response.getBody();
    assertThat(body.has("page") && body.has("pageSize") && body.has("totalCount")).isTrue();
    JsonNode current = ApiSupport.product(http, "EVERYDAY_CURRENT");
    assertThat(current.get("productType").asText()).isEqualTo("CURRENT");
    assertThat(current.get("rateDescription").asText()).isEqualTo("0.50% AER (variable)");
    assertThat(current.get("rateBasisPoints").asInt()).isEqualTo(50);
    assertThat(current.get("accessTermsText").asText())
        .isEqualTo("Instantly, by debit card, online and mobile banking and cash machines");
    assertThat(current.get("isActive").asBoolean()).isTrue();
    JsonNode saver = ApiSupport.product(http, "EASY_ACCESS_SAVER");
    assertThat(saver.get("rateDescription").asText()).isEqualTo("4.10% AER (variable)");
    assertThat(saver.get("accessTermsText").asText())
        .isEqualTo("Withdraw online at any time to your nominated bank account");
    assertThat(ApiSupport.product(http, "BASIC_BANK_ACCOUNT").get("productType").asText()).isEqualTo("BASIC_BANK");
  }

  @Test
  void productsFilterByTypeAndLookUpByIdsOmittingUnknownOnes() {
    ResponseEntity<JsonNode> savings = ApiSupport.get(http, "/api/v1/products?productType=SAVINGS", null);
    assertThat(savings.getBody().get("items")).hasSize(1);

    String saverId = ApiSupport.product(http, "EASY_ACCESS_SAVER").get("id").asText();
    ResponseEntity<JsonNode> byIds = ApiSupport.get(http, "/api/v1/products?ids=" + saverId + "," + UUID.randomUUID(),
        null);
    assertThat(byIds.getStatusCode().value()).isEqualTo(200);
    assertThat(byIds.getBody().get("items")).hasSize(1);
    assertThat(byIds.getBody().get("items").get(0).get("id").asText()).isEqualTo(saverId);
  }

  @Test
  void aSingleProductIsPublicAndAnUnknownOneIs404() {
    String id = ApiSupport.product(http, "EASY_ACCESS_SAVER").get("id").asText();
    assertThat(ApiSupport.get(http, "/api/v1/products/" + id, null).getStatusCode().value()).isEqualTo(200);
    ResponseEntity<JsonNode> missing = ApiSupport.get(http, "/api/v1/products/" + UUID.randomUUID(), null);
    assertThat(missing.getStatusCode().value()).isEqualTo(404);
    assertThat(missing.getBody().get("code").asText()).isEqualTo("NOT_FOUND");
  }

  @Test
  void tooManyIdsAndABadPageSizeAreBadRequests() {
    String many = String.join(",", java.util.stream.IntStream.range(0, 101).mapToObj(i -> UUID.randomUUID().toString())
        .toList());
    assertThat(ApiSupport.get(http, "/api/v1/products?ids=" + many, null).getStatusCode().value()).isEqualTo(400);
    assertThat(ApiSupport.get(http, "/api/v1/products?size=100000", null).getStatusCode().value()).isEqualTo(400);
  }
}
