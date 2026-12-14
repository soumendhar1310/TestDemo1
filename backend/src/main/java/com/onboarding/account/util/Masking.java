package com.onboarding.account.util;

/** Masks personal data before it reaches logs or audit detail. */
public final class Masking {

  private Masking() {}

  /** {@code amara@demo.local} becomes {@code a***@***}. */
  public static String loginName(String value) {
    if (value == null || value.isBlank()) {
      return "***";
    }
    return value.charAt(0) + "***" + (value.indexOf('@') > 0 ? "@***" : "");
  }
}
