package com.onboarding.account.unit;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.onboarding.account.dto.common.FieldViolation;
import com.onboarding.account.exception.ConflictException;
import com.onboarding.account.exception.GateFailedException;
import com.onboarding.account.exception.NotFoundException;
import com.onboarding.account.exception.PolicyNotConfiguredException;
import com.onboarding.account.exception.ValidationException;
import com.onboarding.account.web.GlobalExceptionHandler;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

class GlobalExceptionHandlerTest {

  record Body(@NotBlank String name) {}

  @RestController
  static class Thrower {
    @GetMapping("/notfound") String notFound() { throw new NotFoundException("nope"); }
    @GetMapping("/conflict") String conflict() { throw new ConflictException("clash"); }
    @GetMapping("/integrity") String integrity() { throw new DataIntegrityViolationException("uq_x violated for a@b.c"); }
    @GetMapping("/policy") String policy() { throw new PolicyNotConfiguredException("some.key"); }
    @GetMapping("/boom") String boom() { throw new IllegalStateException("secret detail a@b.c"); }
    @GetMapping("/gates") String gates() {
      throw new GateFailedException("OPENING_GATES_FAILED", "Not ready", List.of("IDENTITY", "SCREENING"));
    }
    @GetMapping("/validation") String validation() {
      throw new ValidationException("bad", List.of(new FieldViolation("dob", "PAST", "must be in the past")));
    }
    @PostMapping("/body") String body(@Valid @RequestBody Body body) { return body.name(); }
  }

  MockMvc mvc;

  @BeforeEach
  void setUp() {
    MDC.put("correlationId", "corr-12345678");
    mvc = MockMvcBuilders.standaloneSetup(new Thrower()).setControllerAdvice(new GlobalExceptionHandler()).build();
  }

  @Test
  void notFoundIs404ProblemJsonWithCodeAndCorrelationId() throws Exception {
    mvc.perform(get("/notfound")).andExpect(status().isNotFound())
        .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
        .andExpect(jsonPath("$.code").value("NOT_FOUND"))
        .andExpect(jsonPath("$.correlationId").value("corr-12345678"))
        .andExpect(jsonPath("$.errors", hasSize(0)))
        .andExpect(jsonPath("$.failingGates", hasSize(0)));
  }

  @Test
  void dataIntegrityViolationMapsTo409WithoutLeakingDetail() throws Exception {
    mvc.perform(get("/integrity")).andExpect(status().isConflict())
        .andExpect(jsonPath("$.code").value("CONFLICT"))
        .andExpect(content().string(org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString("a@b.c"))));
  }

  @Test
  void conflictIs409() throws Exception {
    mvc.perform(get("/conflict")).andExpect(status().isConflict());
  }

  @Test
  void unconfiguredPolicyFailsSafeWith503() throws Exception {
    mvc.perform(get("/policy")).andExpect(status().isServiceUnavailable())
        .andExpect(jsonPath("$.code").value("POLICY_NOT_CONFIGURED"));
  }

  @Test
  void unexpectedErrorIs500AndHidesTheMessage() throws Exception {
    mvc.perform(get("/boom")).andExpect(status().isInternalServerError())
        .andExpect(jsonPath("$.code").value("INTERNAL_SERVER_ERROR"))
        .andExpect(content().string(org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString("secret"))));
  }

  @Test
  void failingGatesAreListed() throws Exception {
    mvc.perform(get("/gates")).andExpect(status().isConflict())
        .andExpect(jsonPath("$.code").value("OPENING_GATES_FAILED"))
        .andExpect(jsonPath("$.failingGates[0]").value("IDENTITY"))
        .andExpect(jsonPath("$.failingGates[1]").value("SCREENING"));
  }

  @Test
  void domainValidationListsFieldErrors() throws Exception {
    mvc.perform(get("/validation")).andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
        .andExpect(jsonPath("$.errors[0].field").value("dob"));
  }

  @Test
  void beanValidationListsFieldErrors() throws Exception {
    mvc.perform(post("/body").contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"\"}"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
        .andExpect(jsonPath("$.errors[0].field").value("name"));
  }

  @Test
  void unreadableBodyIs400() throws Exception {
    mvc.perform(post("/body").contentType(MediaType.APPLICATION_JSON).content("{not json"))
        .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("BAD_REQUEST"));
  }

  @Test
  void unknownRouteIs404ProblemJson() throws Exception {
    mvc.perform(get("/nowhere")).andExpect(status().isNotFound());
  }
}
