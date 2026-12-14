package com.onboarding.account.exception;

/** Base for domain errors. Carries a plain HTTP status number so services stay free of web types. */
public class ApiException extends RuntimeException {

  private static final long serialVersionUID = 1L;

  private final int status;
  private final String code;

  public ApiException(int status, String code, String message) {
    super(message);
    this.status = status;
    this.code = code;
  }

  public int getStatus() { return status; }
  public String getCode() { return code; }
}
