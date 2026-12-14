package com.onboarding.account.model;

import java.util.Arrays;

/** Business event names exactly as stored in {@code application_event.event_name}. */
public enum EventName {
  APPLICATION_STARTED("ApplicationStarted"),
  IDENTITY_VERIFIED("IdentityVerified"),
  IDENTITY_FAILED("IdentityFailed"),
  SCREENING_COMPLETED("ScreeningCompleted"),
  REFERRAL_RAISED("ReferralRaised"),
  REFERRAL_DECIDED("ReferralDecided"),
  DECISION_ISSUED("DecisionIssued"),
  ACCOUNT_OPENED("AccountOpened"),
  AGENT_OUTPUT("AgentOutput");

  private final String value;

  EventName(String value) {
    this.value = value;
  }

  public String value() {
    return value;
  }

  public static EventName fromValue(String value) {
    return Arrays.stream(values())
        .filter(n -> n.value.equals(value))
        .findFirst()
        .orElseThrow(() -> new IllegalArgumentException("Unknown event name: " + value));
  }
}
