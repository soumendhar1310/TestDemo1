package com.onboarding.account.dto.auth;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record LoginRequest(
    @com.fasterxml.jackson.annotation.JsonAlias({"email", "username"}) @NotBlank @Size(max = 254) String loginName,
    @NotBlank @Size(max = 200) String password) {

  @Override
  public String toString() {
    return "LoginRequest[loginName=<redacted>, password=<redacted>]";
  }
}
