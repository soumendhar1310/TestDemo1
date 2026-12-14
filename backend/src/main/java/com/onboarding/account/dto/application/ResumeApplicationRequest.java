package com.onboarding.account.dto.application;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ResumeApplicationRequest(@NotBlank @Size(min = 16, max = 200) String resumptionToken) {

  @Override
  public String toString() {
    return "ResumeApplicationRequest[resumptionToken=***]";
  }
}
