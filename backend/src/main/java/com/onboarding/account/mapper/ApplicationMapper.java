package com.onboarding.account.mapper;

import com.onboarding.account.dto.application.AddressInput;
import com.onboarding.account.dto.application.ApplicationResponse;
import com.onboarding.account.dto.application.DeclarationInput;
import com.onboarding.account.dto.application.EligibilityOutcome;
import com.onboarding.account.dto.application.IncomeInput;
import com.onboarding.account.dto.application.PersonalDetailsInput;
import com.onboarding.account.dto.application.VulnerabilityMarkerResponse;
import com.onboarding.account.model.AddressHistory;
import com.onboarding.account.model.Applicant;
import com.onboarding.account.model.Application;
import com.onboarding.account.model.Declaration;
import com.onboarding.account.model.EligibilityAssessment;
import com.onboarding.account.model.IncomeSourceOfFunds;
import com.onboarding.account.model.VulnerabilityMarker;

public final class ApplicationMapper {

  private ApplicationMapper() {}

  public static ApplicationResponse toResponse(Application a) {
    long version = a.getVersion() == null ? 0L : a.getVersion();
    return new ApplicationResponse(a.getId(), a.getApplicationReference(), a.getApplicantId(), a.getProductId(),
        a.getLifecycleState(), a.getStartedAt(), a.getSubmittedAt(), a.getLastResumedAt(), a.getTerminalAt(),
        a.getLastMeaningfulStage(), version);
  }

  /** Null until the applicant has saved a date of birth (the details form has not been captured). */
  public static PersonalDetailsInput toPersonal(Applicant a) {
    if (a.getDateOfBirth() == null) {
      return null;
    }
    return new PersonalDetailsInput(a.getGivenName(), a.getFamilyName(), a.getPreferredName(), a.getDateOfBirth(),
        a.getPhone());
  }

  public static AddressInput toAddress(AddressHistory a) {
    return new AddressInput(a.getAddressLine1(), a.getAddressLine2(), a.getTownCity(), a.getRegion(),
        a.getPostcode(), a.getCountryCode(), a.getResidentFrom(), a.getResidentTo(), a.isCurrent());
  }

  public static IncomeInput toIncome(IncomeSourceOfFunds i) {
    return new IncomeInput(i.getAnnualIncomeMinor(), i.getCurrencyCode(), i.getSourceOfFundsCategory(),
        i.getSourceOfFundsText(), i.getOpenBankingConsentReference());
  }

  public static DeclarationInput toDeclaration(Declaration d) {
    return new DeclarationInput(d.getDeclarationType(), d.getDeclarationVersion(), d.isAffirmed());
  }

  public static EligibilityOutcome toOutcome(EligibilityAssessment e, String rulesetLabel) {
    return new EligibilityOutcome(e.isEligible(), e.isBasicAccountEligible(), e.getOutcomeReasonCode(),
        rulesetLabel, e.getAssessedAt());
  }

  public static VulnerabilityMarkerResponse toMarker(VulnerabilityMarker m) {
    return new VulnerabilityMarkerResponse(m.getId(), m.getApplicantId(), m.getApplicationId(),
        m.getSupportNeedCategory(), m.getSupportNeedNote(), m.isConsented(), m.getConsentedAt(), m.getRevokedAt());
  }
}
