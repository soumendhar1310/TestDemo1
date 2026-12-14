package com.onboarding.account.service;

import com.onboarding.account.exception.ForbiddenException;
import com.onboarding.account.exception.NotFoundException;
import com.onboarding.account.model.Application;
import com.onboarding.account.model.OnboardingRole;
import com.onboarding.account.repository.ApplicationRepository;
import com.onboarding.account.security.CurrentUser;
import java.util.UUID;
import org.springframework.stereotype.Component;

/** Ownership and role checks for application-scoped operations, in one place. */
@Component
public class ApplicationAccess {

  private final ApplicationRepository applications;

  public ApplicationAccess(ApplicationRepository applications) {
    this.applications = applications;
  }

  /** Readable by the owning applicant or an onboarding analyst. 404 when missing, 403 when not permitted. */
  public Application readable(UUID applicationId, CurrentUser user) {
    Application application = applications.findById(applicationId)
        .orElseThrow(() -> new NotFoundException("Application not found"));
    boolean owner = user.isApplicant() && application.getApplicantId().equals(user.principalId());
    boolean analyst = user.isAnalyst() && user.hasRole(OnboardingRole.ONBOARDING_ANALYST);
    if (!owner && !analyst) {
      throw new ForbiddenException("You do not have access to this application");
    }
    return application;
  }

  /** The signed-in analyst's id; anyone else is refused. */
  public java.util.UUID analyst(CurrentUser user) {
    if (!user.isAnalyst() || !user.hasRole(OnboardingRole.ONBOARDING_ANALYST)) {
      throw new ForbiddenException("Only an onboarding analyst can do this");
    }
    return user.principalId();
  }

  /** Writable only by the owning applicant. */
  public Application owned(UUID applicationId, CurrentUser user) {
    Application application = applications.findById(applicationId)
        .orElseThrow(() -> new NotFoundException("Application not found"));
    if (!user.isApplicant() || !application.getApplicantId().equals(user.principalId())) {
      throw new ForbiddenException("You do not have access to this application");
    }
    return application;
  }
}
