package com.onboarding.account.exception;

import com.onboarding.account.dto.common.FieldViolation;
import java.util.List;

public class ValidationException extends ApiException {

  private static final long serialVersionUID = 1L;

  private final transient List<FieldViolation> errors;

  public ValidationException(String message, List<FieldViolation> errors) {
    super(400, "VALIDATION_FAILED", message);
    this.errors = List.copyOf(errors);
  }

  public List<FieldViolation> getErrors() { return errors; }
}
