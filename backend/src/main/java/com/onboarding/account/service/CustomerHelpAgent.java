package com.onboarding.account.service;

import com.onboarding.account.model.AgentType;
import com.onboarding.account.model.Application;
import com.onboarding.account.repository.ApplicationRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Explains where the application is. Scope is status help only; it never reads screening or risk data. */
@Component
public class CustomerHelpAgent implements AdvisoryAgent {

  private final ApplicationRepository applications;

  public CustomerHelpAgent(ApplicationRepository applications) {
    this.applications = applications;
  }

  @Override
  public AgentType type() {
    return AgentType.CUSTOMER_HELP;
  }

  @Override
  @Transactional(readOnly = true)
  public Output run(Context context) {
    Application a = applications.findById(context.applicationId()).orElseThrow();
    String text = switch (a.getLifecycleState()) {
      case STARTED -> "Your application has started. Add your details to continue.";
      case DETAILS_CAPTURED -> "Your details are saved. The next step is checking your identity.";
      case IDENTITY_PENDING -> "We are checking your identity. This can take a few minutes.";
      case SCREENING -> "We are running our checks. You do not need to do anything.";
      case MANUAL_REVIEW -> "Our team is reviewing your application and will reply by the date shown on the status page.";
      case APPROVED -> "Your application is approved. Accept the terms and add a payee to open your account.";
      case ACCOUNT_OPENED -> "Your account is open.";
      case DECLINED -> "A decision has been made. The status page shows the reasons.";
      case ABANDONED -> "This application is closed.";
    };
    int asked = context.question() == null ? 0 : context.question().length();
    return new Output(text + " This is general help only.", "application:" + a.getApplicationReference(),
        "application:" + a.getId() + "; question length " + asked);
  }
}
