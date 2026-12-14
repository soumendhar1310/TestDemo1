package com.onboarding.account.dto.application;

import com.onboarding.account.dto.auth.LoginResponse;
import java.time.Instant;

/** The raw resumption token is returned only here; only its SHA-256 hash is stored. */
public record StartApplicationResponse(
    ApplicationResponse application, boolean restored, String resumptionToken, Instant resumptionTokenExpiresAt,
    LoginResponse session) {

  @Override
  public String toString() {
    return "StartApplicationResponse[application=" + application + ", restored=" + restored + "]";
  }
}
