package com.onboarding.account;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.onboarding.account.support.IntegrationTest;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.web.client.TestRestTemplate;

/** Writes the committed contract {@code backend/openapi.json}; CI fails on any diff. */
@IntegrationTest
class OpenApiExportTest {

  @Autowired TestRestTemplate http;

  @Test
  void exportsOpenApiJson() throws Exception {
    String raw = http.getForObject("/v3/api-docs", String.class);
    ObjectMapper mapper = new ObjectMapper().enable(SerializationFeature.INDENT_OUTPUT)
        .enable(SerializationFeature.ORDER_MAP_ENTRIES_BY_KEYS);
    JsonNode tree = mapper.readTree(raw);
    assertThat(tree.at("/paths").has("/api/v1/auth/login")).isTrue();
    assertThat(tree.at("/paths").has("/api/v1/auth/logout")).isTrue();
    assertThat(tree.at("/paths").has("/api/v1/auth/me")).isTrue();
    Object sorted = mapper.treeToValue(tree, Object.class);
    String pretty = mapper.writeValueAsString(sorted) + "\n";
    Files.writeString(Path.of("openapi.json"), pretty, StandardCharsets.UTF_8);
  }
}
