package com.onboarding.account.web;

import com.onboarding.account.dto.common.FieldViolation;
import com.onboarding.account.exception.ApiException;
import com.onboarding.account.exception.GateFailedException;
import com.onboarding.account.exception.ValidationException;
import jakarta.validation.ConstraintViolationException;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.orm.jpa.JpaSystemException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.validation.method.ParameterErrors;
import org.springframework.validation.method.ParameterValidationResult;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/** One place that turns every failure into an RFC 9457 {@code application/problem+json} body. */
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

  private static final Logger LOG = LoggerFactory.getLogger(GlobalExceptionHandler.class);

  @ExceptionHandler(GateFailedException.class)
  ResponseEntity<ProblemDetail> gate(GateFailedException e) {
    return respond(ProblemFactory.of(e.getStatus(), e.getCode(), e.getMessage(), List.of(), e.getFailingGates()));
  }

  @ExceptionHandler(ValidationException.class)
  ResponseEntity<ProblemDetail> validation(ValidationException e) {
    return respond(ProblemFactory.of(e.getStatus(), e.getCode(), e.getMessage(), e.getErrors(), List.of()));
  }

  @ExceptionHandler(ApiException.class)
  ResponseEntity<ProblemDetail> api(ApiException e) {
    return respond(ProblemFactory.of(e.getStatus(), e.getCode(), e.getMessage()));
  }

  @ExceptionHandler(ConstraintViolationException.class)
  ResponseEntity<ProblemDetail> constraint(ConstraintViolationException e) {
    List<FieldViolation> errors = e.getConstraintViolations().stream()
        .map(v -> new FieldViolation(v.getPropertyPath().toString(), "INVALID", v.getMessage())).toList();
    return respond(ProblemFactory.of(400, "VALIDATION_FAILED", "The request is not valid", errors, List.of()));
  }

  @ExceptionHandler(DataIntegrityViolationException.class)
  ResponseEntity<ProblemDetail> integrity(DataIntegrityViolationException e) {
    LOG.warn("Data integrity violation: {}", e.getClass().getSimpleName());
    return respond(ProblemFactory.of(409, "CONFLICT", "The change conflicts with existing data"));
  }

  /** The SQLite driver reports a constraint failure as a generic JPA system error; it is still a 409. */
  @ExceptionHandler(JpaSystemException.class)
  ResponseEntity<ProblemDetail> jpaSystem(JpaSystemException e) {
    if (String.valueOf(e.getMostSpecificCause().getMessage()).contains("SQLITE_CONSTRAINT")) {
      LOG.warn("Data integrity violation (sqlite)");
      return respond(ProblemFactory.of(409, "CONFLICT", "The change conflicts with existing data"));
    }
    LOG.error("Unhandled persistence error", e);
    return respond(ProblemFactory.of(500, "INTERNAL_ERROR", "An unexpected error occurred"));
  }

  @ExceptionHandler(OptimisticLockingFailureException.class)
  ResponseEntity<ProblemDetail> optimistic(OptimisticLockingFailureException e) {
    return respond(ProblemFactory.of(409, "CONFLICT", "The record was changed by someone else; reload and retry"));
  }

  @ExceptionHandler(AccessDeniedException.class)
  ResponseEntity<ProblemDetail> denied(AccessDeniedException e) {
    return respond(ProblemFactory.of(403, "FORBIDDEN", "You do not have access to this resource"));
  }

  @ExceptionHandler(Exception.class)
  ResponseEntity<ProblemDetail> unexpected(Exception e) {
    LOG.error("Unhandled error of type {}", e.getClass().getName(), e);
    return respond(ProblemFactory.of(500, "INTERNAL_SERVER_ERROR", "An unexpected error occurred"));
  }

  @Override
  protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException ex,
      HttpHeaders headers, HttpStatusCode status, WebRequest request) {
    List<FieldViolation> errors = ex.getBindingResult().getFieldErrors().stream()
        .map(f -> new FieldViolation(f.getField(), f.getCode() == null ? "INVALID" : f.getCode(),
            f.getDefaultMessage() == null ? "Invalid value" : f.getDefaultMessage()))
        .toList();
    return body(ProblemFactory.of(400, "VALIDATION_FAILED", "The request is not valid", errors, List.of()));
  }

  /** Raised instead of the above when a controller method also validates a header or parameter. */
  @Override
  protected ResponseEntity<Object> handleHandlerMethodValidationException(HandlerMethodValidationException ex,
      HttpHeaders headers, HttpStatusCode status, WebRequest request) {
    List<FieldViolation> errors = new java.util.ArrayList<>();
    for (ParameterValidationResult result : ex.getParameterValidationResults()) {
      if (result instanceof ParameterErrors parameterErrors) {
        parameterErrors.getFieldErrors().forEach(f -> errors.add(new FieldViolation(f.getField(),
            f.getCode() == null ? "INVALID" : f.getCode(),
            f.getDefaultMessage() == null ? "Invalid value" : f.getDefaultMessage())));
      } else {
        String name = result.getMethodParameter().getParameterName();
        result.getResolvableErrors().forEach(e -> errors.add(new FieldViolation(name == null ? "request" : name,
            "INVALID", e.getDefaultMessage() == null ? "Invalid value" : e.getDefaultMessage())));
      }
    }
    return body(ProblemFactory.of(400, "VALIDATION_FAILED", "The request is not valid", errors, List.of()));
  }

  @Override
  protected ResponseEntity<Object> handleHttpMessageNotReadable(HttpMessageNotReadableException ex,
      HttpHeaders headers, HttpStatusCode status, WebRequest request) {
    return body(ProblemFactory.of(400, "BAD_REQUEST", "The request body could not be read"));
  }

  @Override
  protected ResponseEntity<Object> handleExceptionInternal(Exception ex, Object body, HttpHeaders headers,
      HttpStatusCode statusCode, WebRequest request) {
    int status = statusCode.value();
    String code = switch (HttpStatus.resolve(status) == null ? HttpStatus.INTERNAL_SERVER_ERROR
        : HttpStatus.valueOf(status)) {
      case BAD_REQUEST -> "BAD_REQUEST";
      case NOT_FOUND -> "NOT_FOUND";
      case METHOD_NOT_ALLOWED -> "METHOD_NOT_ALLOWED";
      case NOT_ACCEPTABLE -> "NOT_ACCEPTABLE";
      case UNSUPPORTED_MEDIA_TYPE -> "UNSUPPORTED_MEDIA_TYPE";
      default -> status >= 500 ? "INTERNAL_SERVER_ERROR" : "BAD_REQUEST";
    };
    String detail = status >= 500 ? "An unexpected error occurred"
        : body instanceof ProblemDetail pd && pd.getDetail() != null ? pd.getDetail() : "The request failed";
    return ResponseEntity.status(statusCode).headers(headers == null ? new HttpHeaders() : headers)
        .contentType(MediaType.APPLICATION_PROBLEM_JSON).body(ProblemFactory.of(status, code, detail));
  }

  private ResponseEntity<Object> body(ProblemDetail problem) {
    return ResponseEntity.status(problem.getStatus()).contentType(MediaType.APPLICATION_PROBLEM_JSON).body(problem);
  }

  private ResponseEntity<ProblemDetail> respond(ProblemDetail problem) {
    return ResponseEntity.status(problem.getStatus()).contentType(MediaType.APPLICATION_PROBLEM_JSON).body(problem);
  }
}
