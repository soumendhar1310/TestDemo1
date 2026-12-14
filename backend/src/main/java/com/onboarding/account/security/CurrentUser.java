package com.onboarding.account.security;

import java.util.Set;
import java.util.UUID;

/** The authenticated caller. {@code principalId} is the applicant or analyst id. */
public record CurrentUser(
    UUID userId, UUID sessionId, String loginName, String principalType, UUID principalId, Set<String> roles) {

  public boolean hasRole(String role) {
    return roles.contains(role);
  }

  public boolean isAnalyst() {
    return "ANALYST".equals(principalType);
  }

  public boolean isApplicant() {
    return "APPLICANT".equals(principalType);
  }
}
