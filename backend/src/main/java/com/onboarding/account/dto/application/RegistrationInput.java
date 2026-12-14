package com.onboarding.account.dto.application;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Creates the applicant and sign-in for a new visitor. Personal data and the password stay out of toString. */
public record RegistrationInput(
    @NotBlank @Size(max = 100) String givenName,
    @NotBlank @Size(max = 100) String familyName,
    @NotBlank @Email @Size(max = 254) String email,
    @NotBlank @Size(min = 12, max = 128) String password) {

  @Override
  public String toString() {
    return "RegistrationInput[redacted]";
  }
}
