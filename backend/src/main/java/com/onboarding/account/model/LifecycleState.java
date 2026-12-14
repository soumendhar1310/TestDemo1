package com.onboarding.account.model;

/** Application lifecycle. STARTED is the sole initial state; the last three are terminal. */
public enum LifecycleState {
  STARTED, DETAILS_CAPTURED, IDENTITY_PENDING, SCREENING, MANUAL_REVIEW, APPROVED, ACCOUNT_OPENED, DECLINED, ABANDONED;

  public boolean isTerminal() {
    return this == ACCOUNT_OPENED || this == DECLINED || this == ABANDONED;
  }
}
