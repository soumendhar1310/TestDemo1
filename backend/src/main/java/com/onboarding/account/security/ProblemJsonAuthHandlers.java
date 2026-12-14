package com.onboarding.account.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.onboarding.account.web.ProblemFactory;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;

/** 401 and 403 produced inside the security filter chain use the same problem+json shape as controllers. */
@Component
public class ProblemJsonAuthHandlers implements AuthenticationEntryPoint, AccessDeniedHandler {

  private final ObjectMapper mapper;

  public ProblemJsonAuthHandlers(ObjectMapper mapper) {
    this.mapper = mapper;
  }

  @Override
  public void commence(HttpServletRequest request, HttpServletResponse response, AuthenticationException ex)
      throws IOException {
    write(response, ProblemFactory.of(401, "UNAUTHENTICATED", "Authentication is required"));
  }

  @Override
  public void handle(HttpServletRequest request, HttpServletResponse response, AccessDeniedException ex)
      throws IOException {
    write(response, ProblemFactory.of(403, "FORBIDDEN", "You do not have access to this resource"));
  }

  private void write(HttpServletResponse response, ProblemDetail problem) throws IOException {
    response.setStatus(problem.getStatus());
    response.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
    mapper.writeValue(response.getWriter(), problem);
  }
}
