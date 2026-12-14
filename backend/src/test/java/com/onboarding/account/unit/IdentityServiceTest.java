package com.onboarding.account.unit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.onboarding.account.dto.identity.RecordBiometricEnrolmentRequest;
import com.onboarding.account.dto.identity.SubmitFallbackDocumentRequest;
import com.onboarding.account.exception.ApiException;
import com.onboarding.account.exception.ForbiddenException;
import com.onboarding.account.exception.RateLimitedException;
import com.onboarding.account.exception.ValidationException;
import com.onboarding.account.model.DocumentType;
import com.onboarding.account.model.EnrolmentStatus;
import com.onboarding.account.model.UserCredential;
import com.onboarding.account.repository.ApplicationRepository;
import com.onboarding.account.repository.BiometricEnrollmentReferenceRepository;
import com.onboarding.account.repository.IdentityDocumentRepository;
import com.onboarding.account.repository.IdentityVerificationRepository;
import com.onboarding.account.repository.UserCredentialRepository;
import com.onboarding.account.repository.WorkItemRepository;
import com.onboarding.account.security.CurrentUser;
import com.onboarding.account.security.LoginRateLimiter;
import com.onboarding.account.service.ApplicationAccess;
import com.onboarding.account.service.AuditService;
import com.onboarding.account.service.IdempotencyService;
import com.onboarding.account.service.IdentityService;
import com.onboarding.account.service.LifecycleStateMachine;
import com.onboarding.account.service.PolicyService;
import com.onboarding.account.service.WorkItemService;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

class IdentityServiceTest {

  private static final Instant NOW = Instant.parse("2025-06-01T10:00:00Z");

  private final UUID applicantId = UUID.randomUUID();
  private final CurrentUser applicant =
      new CurrentUser(UUID.randomUUID(), UUID.randomUUID(), "a@demo.local", "APPLICANT", applicantId, Set.of("APPLICANT"));
  private UserCredentialRepository credentials;
  private LoginRateLimiter limiter;
  private BiometricEnrollmentReferenceRepository biometrics;
  private PolicyService policies;
  private PasswordEncoder encoder;
  private IdentityService service;

  @BeforeEach
  void setUp() {
    credentials = mock(UserCredentialRepository.class);
    limiter = mock(LoginRateLimiter.class);
    biometrics = mock(BiometricEnrollmentReferenceRepository.class);
    policies = mock(PolicyService.class);
    encoder = new BCryptPasswordEncoder(4);
    service = new IdentityService(mock(ApplicationAccess.class), mock(ApplicationRepository.class),
        mock(IdentityVerificationRepository.class), mock(IdentityDocumentRepository.class), biometrics, credentials,
        mock(WorkItemRepository.class), mock(WorkItemService.class), mock(IdempotencyService.class),
        mock(LifecycleStateMachine.class), policies, encoder, limiter, mock(AuditService.class),
        Clock.fixed(NOW, ZoneOffset.UTC));
  }

  @Test
  void passcodeMustBeSixToTwelveDigitsAndIsStoredAsBcryptOnly() {
    UserCredential credential = UserCredential.forApplicant(applicant.userId(), "a@demo.local", applicantId, "x");
    when(credentials.findById(applicant.userId())).thenReturn(Optional.of(credential));

    assertThatThrownBy(() -> service.setPasscode(applicant, "12ab56")).isInstanceOf(ValidationException.class);
    assertThatThrownBy(() -> service.setPasscode(applicant, "12345")).isInstanceOf(ValidationException.class);
    assertThatThrownBy(() -> service.setPasscode(applicant, "1234567890123")).isInstanceOf(ValidationException.class);
    verify(credentials, never()).save(any());

    service.setPasscode(applicant, "123456");
    assertThat(credential.getPasscodeHash()).startsWith("$2").doesNotContain("123456");
    assertThat(encoder.matches("123456", credential.getPasscodeHash())).isTrue();
    assertThat(credential.getPasscodeSetAt()).isEqualTo(NOW);
  }

  @Test
  void aWrongPasscodeIsLoggedAsAFailedAttemptAndReturns401() {
    UserCredential credential = UserCredential.forApplicant(applicant.userId(), "a@demo.local", applicantId, "x");
    credential.setPasscode(encoder.encode("123456"), NOW);
    when(credentials.findById(applicant.userId())).thenReturn(Optional.of(credential));

    assertThatThrownBy(() -> service.verifyPasscode(applicant, "654321", "10.0.0.1"))
        .isInstanceOfSatisfying(ApiException.class, e -> {
          assertThat(e.getStatus()).isEqualTo(401);
          assertThat(e.getCode()).isEqualTo("INVALID_CREDENTIALS");
        });
    verify(limiter).record(anyString(), anyString(), org.mockito.ArgumentMatchers.eq(
        com.onboarding.account.model.LoginOutcome.FAILURE));
  }

  @Test
  void aBlockedCallerIsRateLimitedBeforeAnyComparison() {
    when(limiter.isBlocked(anyString(), anyString())).thenReturn(true);
    assertThatThrownBy(() -> service.verifyPasscode(applicant, "123456", "10.0.0.1"))
        .isInstanceOf(RateLimitedException.class);
    verify(credentials, never()).findById(any());
  }

  @Test
  void anAnalystCannotSetAPasscode() {
    CurrentUser analyst = new CurrentUser(UUID.randomUUID(), UUID.randomUUID(), "x", "ANALYST", UUID.randomUUID(),
        Set.of("ONBOARDING_ANALYST"));
    assertThatThrownBy(() -> service.setPasscode(analyst, "123456")).isInstanceOf(ForbiddenException.class);
  }

  @Test
  void biometricEnrolmentIsForTheSignedInApplicantAndNeedsAReferenceWhenEnrolled() {
    assertThatThrownBy(() -> service.recordBiometricEnrolment(UUID.randomUUID(), applicant,
        new RecordBiometricEnrolmentRequest(EnrolmentStatus.ENROLLED, "vault/ref-1")))
        .isInstanceOf(ForbiddenException.class);
    assertThatThrownBy(() -> service.recordBiometricEnrolment(applicantId, applicant,
        new RecordBiometricEnrolmentRequest(EnrolmentStatus.ENROLLED, null)))
        .isInstanceOf(ValidationException.class);
    assertThatThrownBy(() -> service.recordBiometricEnrolment(applicantId, applicant,
        new RecordBiometricEnrolmentRequest(EnrolmentStatus.ENROLLED, "has spaces and <markup>")))
        .isInstanceOf(ValidationException.class);
  }

  @Test
  void anExpiredDocumentIsRejectedWithDocumentExpired() {
    when(policies.getText(PolicyService.IDENTITY_FALLBACK_DOCUMENT_TYPES)).thenReturn("PASSPORT,DRIVING_LICENCE");
    var access = mock(ApplicationAccess.class);
    var idempotency = mock(IdempotencyService.class);
    when(idempotency.begin(anyString(), anyString(), anyString(), anyString(), any()))
        .thenReturn(com.onboarding.account.dto.common.IdempotencyOutcome.proceed());
    IdentityService withAccess = new IdentityService(access, mock(ApplicationRepository.class),
        mock(IdentityVerificationRepository.class), mock(IdentityDocumentRepository.class), biometrics, credentials,
        mock(WorkItemRepository.class), mock(WorkItemService.class), idempotency, mock(LifecycleStateMachine.class),
        policies, encoder, limiter, mock(AuditService.class), Clock.fixed(NOW, ZoneOffset.UTC));
    UUID applicationId = UUID.randomUUID();
    when(access.owned(any(), any())).thenReturn(mock(com.onboarding.account.model.Application.class));

    assertThatThrownBy(() -> withAccess.submitFallbackDocument(applicationId, applicant, "key-12345678",
        new SubmitFallbackDocumentRequest(DocumentType.PASSPORT, LocalDate.of(2025, 6, 1), "vault/doc-1")))
        .isInstanceOfSatisfying(ApiException.class, e -> {
          assertThat(e.getStatus()).isEqualTo(400);
          assertThat(e.getCode()).isEqualTo("DOCUMENT_EXPIRED");
        });
  }
}
