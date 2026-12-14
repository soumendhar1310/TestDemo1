package com.onboarding.account.mapper;

import com.onboarding.account.dto.people.ApplicantResponse;
import com.onboarding.account.model.Applicant;

public final class ApplicantMapper {

  private ApplicantMapper() {}

  public static ApplicantResponse toResponse(Applicant a) {
    return new ApplicantResponse(a.getId(), a.getGivenName(), a.getFamilyName(), a.getPreferredName(),
        a.getDateOfBirth(), a.getEmail(), a.getPhone());
  }
}
