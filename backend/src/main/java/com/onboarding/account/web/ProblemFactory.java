package com.onboarding.account.web;

import com.onboarding.account.dto.common.FieldViolation;
import com.onboarding.account.util.CorrelationContext;
import java.net.URI;
import java.util.List;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;

/** Builds the one RFC 9457 body shape: code, correlationId, errors[] and failingGates[]. */
public final class ProblemFactory {

  private ProblemFactory() {}

  public static ProblemDetail of(int status, String code, String detail) {
    return of(status, code, detail, List.of(), List.of());
  }

  public static ProblemDetail of(int status, String code, String detail, List<FieldViolation> errors,
      List<String> failingGates) {
    ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatusCode.valueOf(status), detail);
    problem.setType(URI.create("urn:problem:" + code.toLowerCase(java.util.Locale.ROOT).replace('_', '-')));
    problem.setTitle(code);
    problem.setProperty("code", code);
    problem.setProperty("correlationId", CorrelationContext.current());
    problem.setProperty("errors", errors);
    problem.setProperty("failingGates", failingGates);
    return problem;
  }
}
