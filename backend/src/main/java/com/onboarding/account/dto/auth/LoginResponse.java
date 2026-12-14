package com.onboarding.account.dto.auth;

import java.time.Instant;

public record LoginResponse(String token, String tokenType, Instant expiresAt, PrincipalResponse principal) {

  @Override
  public String toString() {
    return "LoginResponse[token=<redacted>, tokenType=" + tokenType + ", expiresAt=" + expiresAt + "]";
  }
}
