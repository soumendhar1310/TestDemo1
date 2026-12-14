package com.onboarding.account.util;

import java.util.UUID;
import org.slf4j.MDC;

/** Reads the current request's correlation id from the logging context (no web types). */
public final class CorrelationContext {

  public static final String MDC_KEY = "correlationId";

  private CorrelationContext() {}

  public static String current() {
    String id = MDC.get(MDC_KEY);
    return id == null || id.isBlank() ? UUID.randomUUID().toString() : id;
  }
}
