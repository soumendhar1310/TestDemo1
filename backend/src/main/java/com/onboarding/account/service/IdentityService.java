package com.onboarding.account.service;

import com.onboarding.account.dto.common.FieldViolation;
import com.onboarding.account.dto.common.IdempotencyOutcome;
import com.onboarding.account.dto.identity.BiometricEnrollmentReferenceResponse;
import com.onboarding.account.dto.identity.FallbackDocumentResponse;
import com.onboarding.account.dto.identity.FallbackOutcome;
import com.onboarding.account.dto.identity.IdentityDocumentResponse;
import com.onboarding.account.dto.identity.IdentityStatusResponse;
import com.onboarding.account.dto.identity.ReceiptOutcome;
import com.onboarding.account.dto.identity.RecordBiometricEnrolmentRequest;
import com.onboarding.account.dto.identity.SubmitFallbackDocumentRequest;
import com.onboarding.account.dto.work.EnqueueWorkCommand;
import com.onboarding.account.dto.work.WorkItemResponse;
import com.onboarding.account.exception.ApiException;
import com.onboarding.account.exception.ForbiddenException;
import com.onboarding.account.exception.NotFoundException;
import com.onboarding.account.exception.UnauthenticatedException;
import com.onboarding.account.exception.ValidationException;
import com.onboarding.account.mapper.IdentityMapper;
import com.onboarding.account.model.ActorType;
import com.onboarding.account.model.Application;
import com.onboarding.account.model.AuditOutcome;
import com.onboarding.account.model.AuditSeverity;
import com.onboarding.account.model.BiometricEnrollmentReference;
import com.onboarding.account.model.DocumentValidationStatus;
import com.onboarding.account.model.EnrolmentStatus;
import com.onboarding.account.model.IdentityDocument;
import com.onboarding.account.model.IdentityMethod;
import com.onboarding.account.model.IdentityResult;
import com.onboarding.account.model.IdentityVerification;
import com.onboarding.account.model.LifecycleState;
import com.onboarding.account.model.LoginOutcome;
import com.onboarding.account.model.MeaningfulStage;
import com.onboarding.account.model.UserCredential;
import com.onboarding.account.model.WorkItem;
import com.onboarding.account.model.WorkStatus;
import com.onboarding.account.model.WorkType;
import com.onboarding.account.repository.ApplicationRepository;
import com.onboarding.account.repository.BiometricEnrollmentReferenceRepository;
import com.onboarding.account.repository.IdentityDocumentRepository;
import com.onboarding.account.repository.IdentityVerificationRepository;
import com.onboarding.account.repository.UserCredentialRepository;
import com.onboarding.account.repository.WorkItemRepository;
import com.onboarding.account.security.CurrentUser;
import com.onboarding.account.security.LoginRateLimiter;
import com.onboarding.account.util.CorrelationContext;
import com.onboarding.account.util.TokenHasher;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * FR-003. Starting a check and submitting a fallback document only queue work; the provider is never called
 * inline. Passcodes are stored as bcrypt hashes only, biometric enrolment as a status and a reference only.
 */
@Service
public class IdentityService {

  static final String OP_START = "startIdentityCheck";
  static final String OP_DOCUMENT = "submitFallbackDocument";
  static final String PASSCODE_PREFIX = "passcode:";
  private static final Pattern PASSCODE = Pattern.compile("[0-9]{6,12}");
  private static final Pattern REFERENCE = Pattern.compile("[A-Za-z0-9._:/#=-]{1,200}");
  private static final Set<WorkStatus> OPEN = Set.of(WorkStatus.PENDING, WorkStatus.CLAIMED, WorkStatus.RETRY_WAIT);

  private final ApplicationAccess access;
  private final ApplicationRepository applications;
  private final IdentityVerificationRepository verifications;
  private final IdentityDocumentRepository documents;
  private final BiometricEnrollmentReferenceRepository biometrics;
  private final UserCredentialRepository credentials;
  private final WorkItemRepository workItemRows;
  private final WorkItemService workItems;
  private final IdempotencyService idempotency;
  private final LifecycleStateMachine stateMachine;
  private final PolicyService policies;
  private final PasswordEncoder encoder;
  private final LoginRateLimiter limiter;
  private final AuditService audit;
  private final Clock clock;

  public IdentityService(ApplicationAccess access, ApplicationRepository applications,
      IdentityVerificationRepository verifications, IdentityDocumentRepository documents,
      BiometricEnrollmentReferenceRepository biometrics, UserCredentialRepository credentials,
      WorkItemRepository workItemRows, WorkItemService workItems, IdempotencyService idempotency,
      LifecycleStateMachine stateMachine, PolicyService policies, PasswordEncoder encoder, LoginRateLimiter limiter,
      AuditService audit, Clock clock) {
    this.access = access;
    this.applications = applications;
    this.verifications = verifications;
    this.documents = documents;
    this.biometrics = biometrics;
    this.credentials = credentials;
    this.workItemRows = workItemRows;
    this.workItems = workItems;
    this.idempotency = idempotency;
    this.stateMachine = stateMachine;
    this.policies = policies;
    this.encoder = encoder;
    this.limiter = limiter;
    this.audit = audit;
    this.clock = clock;
  }

  // ---------------------------------------------------------------- identity check

  /** From DETAILS_CAPTURED or IDENTITY_PENDING: state IDENTITY_PENDING, a PENDING verification and one IDENTITY_CHECK item. */
  @Transactional
  public ReceiptOutcome startCheck(UUID applicationId, CurrentUser user, String idempotencyKey) {
    Application application = access.owned(applicationId, user);
    String principal = "user:" + user.userId();
    IdempotencyOutcome replay = idempotency.begin(OP_START, principal, idempotencyKey, hash(applicationId.toString()),
        applicationId);
    if (replay.replay()) {
      WorkItem item = workItemRows.findById(UUID.fromString(replay.responseReference()))
          .orElseThrow(() -> new NotFoundException("Work item not found"));
      return new ReceiptOutcome(IdentityMapper.toReceipt(item, application), true);
    }
    LifecycleState state = application.getLifecycleState();
    if (state != LifecycleState.DETAILS_CAPTURED && state != LifecycleState.IDENTITY_PENDING) {
      throw new ApiException(409, LifecycleStateMachine.INVALID_STATE_TRANSITION,
          "The identity check cannot start in state " + state);
    }
    String actor = user.principalId().toString();
    Instant now = now();
    Optional<IdentityVerification> current =
        verifications.findByApplicationIdAndCurrentMarker(applicationId, IdentityVerification.CURRENT);
    if (current.isPresent() && current.get().isResolved()) {
      throw new ApiException(409, LifecycleStateMachine.INVALID_STATE_TRANSITION,
          "The identity check already has an outcome");
    }
    if (state == LifecycleState.DETAILS_CAPTURED) {
      stateMachine.transition(application, LifecycleState.IDENTITY_PENDING, actor);
    }
    if (current.isEmpty() || current.get().getVerificationResult() == IdentityResult.UNAVAILABLE) {
      current.ifPresent(old -> {
        old.retire();
        verifications.saveAndFlush(old);
      });
      verifications.saveAndFlush(new IdentityVerification(UUID.randomUUID(), applicationId, IdentityResult.PENDING,
          null, current.map(IdentityVerification::getMethod).orElse(IdentityMethod.DIGITAL),
          CorrelationContext.current()));
    }
    application.markStage(MeaningfulStage.IDENTITY, actor);
    applications.saveAndFlush(application);
    WorkItemResponse queued = workItems.enqueue(new EnqueueWorkCommand(WorkType.IDENTITY_CHECK, applicationId, null,
        null, "identity-" + applicationId + "-" + TokenHasher.sha256Hex(idempotencyKey).substring(0, 24), null));
    audit.record(ActorType.APPLICANT, actor, "IDENTITY_CHECK_STARTED", AuditSeverity.INFO, "application",
        applicationId.toString(), AuditOutcome.SUCCESS, null);
    idempotency.complete(OP_START, principal, idempotencyKey, 202, queued.id().toString());
    WorkItem item = workItemRows.findById(queued.id()).orElseThrow();
    return new ReceiptOutcome(IdentityMapper.toReceipt(item, application), false);
  }

  @Transactional(readOnly = true)
  public IdentityStatusResponse getIdentityStatus(UUID applicationId, CurrentUser user) {
    Application application = access.readable(applicationId, user);
    Optional<IdentityVerification> verification =
        verifications.findByApplicationIdAndCurrentMarker(applicationId, IdentityVerification.CURRENT);
    List<IdentityDocumentResponse> docs = verification
        .map(v -> documents.findByIdentityVerificationIdOrderByCapturedAtAsc(v.getId()).stream()
            .map(IdentityMapper::toResponse).toList())
        .orElse(List.of());
    BiometricEnrollmentReferenceResponse biometric = biometrics.findByApplicantId(application.getApplicantId())
        .map(IdentityMapper::toResponse).orElse(null);
    return new IdentityStatusResponse(applicationId, application.getLifecycleState(),
        verification.map(IdentityMapper::toResponse).orElse(null), docs, biometric);
  }

  /** Records a passport or driving licence by type, expiry and capture reference. No document content is stored. */
  @Transactional
  public FallbackOutcome submitFallbackDocument(UUID applicationId, CurrentUser user, String idempotencyKey,
      SubmitFallbackDocumentRequest request) {
    Application application = access.owned(applicationId, user);
    String principal = "user:" + user.userId();
    IdempotencyOutcome replay = idempotency.begin(OP_DOCUMENT, principal, idempotencyKey,
        hash(applicationId + "|" + request.documentType() + "|" + request.expiryDate() + "|"
            + request.captureReference()), applicationId);
    if (replay.replay()) {
      String[] ids = replay.responseReference().split(",");
      IdentityDocument doc = documents.findById(UUID.fromString(ids[0])).orElseThrow();
      WorkItem item = workItemRows.findById(UUID.fromString(ids[1])).orElseThrow();
      return new FallbackOutcome(new FallbackDocumentResponse(IdentityMapper.toResponse(doc),
          IdentityMapper.toReceipt(item, application)), true);
    }
    validateDocument(request);
    IdentityVerification verification = verifications
        .findByApplicationIdAndCurrentMarker(applicationId, IdentityVerification.CURRENT).orElse(null);
    if (application.getLifecycleState() != LifecycleState.IDENTITY_PENDING || verification == null
        || (verification.getVerificationResult() != IdentityResult.PENDING
            && verification.getVerificationResult() != IdentityResult.UNAVAILABLE)) {
      throw new ApiException(409, LifecycleStateMachine.INVALID_STATE_TRANSITION,
          "A fallback document is accepted only while the identity check is pending or unavailable");
    }
    Instant now = now();
    IdentityDocument document = documents.saveAndFlush(new IdentityDocument(UUID.randomUUID(), verification.getId(),
        request.documentType(), request.expiryDate(), blankToNull(request.captureReference()),
        DocumentValidationStatus.RECEIVED, now));
    verification.useMethod(IdentityMethod.DOCUMENT);
    verifications.saveAndFlush(verification);
    WorkItem open = openIdentityWork(applicationId);
    WorkItemResponse queued = open != null ? null : workItems.enqueue(new EnqueueWorkCommand(WorkType.IDENTITY_CHECK,
        applicationId, null, null, "identity-doc-" + document.getId(), null));
    UUID workItemId = open != null ? open.getId() : queued.id();
    audit.record(ActorType.APPLICANT, user.principalId().toString(), "IDENTITY_DOCUMENT_SUBMITTED",
        AuditSeverity.INFO, "identity_document", document.getId().toString(), AuditOutcome.SUCCESS,
        "type " + request.documentType());
    idempotency.complete(OP_DOCUMENT, principal, idempotencyKey, 202, document.getId() + "," + workItemId);
    WorkItem item = workItemRows.findById(workItemId).orElseThrow();
    return new FallbackOutcome(new FallbackDocumentResponse(IdentityMapper.toResponse(document),
        IdentityMapper.toReceipt(item, application)), false);
  }

  private void validateDocument(SubmitFallbackDocumentRequest request) {
    Set<String> allowed = Set.of(policies.getText(PolicyService.IDENTITY_FALLBACK_DOCUMENT_TYPES).split("\\s*,\\s*"));
    if (!allowed.contains(request.documentType().name())) {
      throw new ValidationException("That document type is not accepted",
          List.of(new FieldViolation("documentType", "NOT_ACCEPTED", "Choose a passport or a driving licence")));
    }
    if (request.captureReference() != null && !request.captureReference().isBlank()
        && !REFERENCE.matcher(request.captureReference()).matches()) {
      throw new ValidationException("The capture reference is not valid",
          List.of(new FieldViolation("captureReference", "INVALID", "Send a reference, never the document itself")));
    }
    LocalDate today = LocalDate.ofInstant(Instant.now(clock), ZoneOffset.UTC);
    if (!request.expiryDate().isAfter(today)) {
      throw new ApiException(400, "DOCUMENT_EXPIRED", "That document has expired; use a document that is in date");
    }
  }

  private WorkItem openIdentityWork(UUID applicationId) {
    return workItemRows.findByApplicationIdAndWorkTypeIn(applicationId, List.of(WorkType.IDENTITY_CHECK)).stream()
        .filter(w -> OPEN.contains(w.getWorkStatus())).findFirst().orElse(null);
  }

  // ---------------------------------------------------------------- passcode

  @Transactional
  public void setPasscode(CurrentUser user, String passcode) {
    requireApplicant(user);
    requirePasscodeShape(passcode);
    UserCredential credential = credentials.findById(user.userId()).orElseThrow(() -> new UnauthenticatedException("Sign in again"));
    credential.setPasscode(encoder.encode(passcode), now());
    credentials.save(credential);
    audit.record(ActorType.APPLICANT, user.principalId().toString(), "PASSCODE_SET", AuditSeverity.INFO,
        "user_credential", user.userId().toString(), AuditOutcome.SUCCESS, null);
  }

  /**
   * Not transactional: the attempt and audit rows of a wrong passcode must commit even though the call then
   * fails. Attempts are rate limited and logged in {@code login_attempt}.
   */
  public void verifyPasscode(CurrentUser user, String passcode, String clientAddress) {
    requireApplicant(user);
    String key = PASSCODE_PREFIX + user.loginName();
    if (limiter.isBlocked(key, clientAddress)) {
      limiter.record(key, clientAddress, LoginOutcome.RATE_LIMITED);
      audit.record(ActorType.APPLICANT, user.principalId().toString(), "PASSCODE_VERIFY", AuditSeverity.WARNING,
          "user_credential", user.userId().toString(), AuditOutcome.DENIED, "rate limited");
      throw new com.onboarding.account.exception.RateLimitedException("Too many attempts; try again later");
    }
    requirePasscodeShape(passcode);
    String hash = credentials.findById(user.userId()).map(UserCredential::getPasscodeHash).orElse(null);
    if (hash == null || !encoder.matches(passcode, hash)) {
      limiter.record(key, clientAddress, LoginOutcome.FAILURE);
      audit.record(ActorType.APPLICANT, user.principalId().toString(), "PASSCODE_VERIFY", AuditSeverity.WARNING,
          "user_credential", user.userId().toString(), AuditOutcome.FAILURE, "passcode did not match");
      throw new ApiException(401, "INVALID_CREDENTIALS", "The passcode is not correct");
    }
    limiter.record(key, clientAddress, LoginOutcome.SUCCESS);
    audit.record(ActorType.APPLICANT, user.principalId().toString(), "PASSCODE_VERIFY", AuditSeverity.INFO,
        "user_credential", user.userId().toString(), AuditOutcome.SUCCESS, null);
  }

  // ---------------------------------------------------------------- biometric

  /** One reference per applicant; a repeat replaces it. Only a status and a secure-store pointer are kept. */
  @Transactional
  public BiometricEnrollmentReferenceResponse recordBiometricEnrolment(UUID applicantId, CurrentUser user,
      RecordBiometricEnrolmentRequest request) {
    requireApplicant(user);
    if (!user.principalId().equals(applicantId)) {
      throw new ForbiddenException("You can only record your own biometric enrolment");
    }
    String reference = blankToNull(request.secureStoreReference());
    if (request.enrolmentStatus() == EnrolmentStatus.ENROLLED && reference == null) {
      throw new ValidationException("A secure-store reference is required",
          List.of(new FieldViolation("secureStoreReference", "REQUIRED", "Send the secure-store reference")));
    }
    if (reference != null && !REFERENCE.matcher(reference).matches()) {
      throw new ValidationException("The secure-store reference is not valid",
          List.of(new FieldViolation("secureStoreReference", "INVALID", "Send a reference, never a template")));
    }
    Instant now = now();
    BiometricEnrollmentReference row = biometrics.findByApplicantId(applicantId)
        .map(existing -> {
          existing.replace(request.enrolmentStatus(), reference, now);
          return existing;
        })
        .orElseGet(() -> new BiometricEnrollmentReference(UUID.randomUUID(), applicantId,
            request.enrolmentStatus(), reference, now));
    BiometricEnrollmentReference saved = biometrics.saveAndFlush(row);
    audit.record(ActorType.APPLICANT, applicantId.toString(), "BIOMETRIC_ENROLMENT_RECORDED", AuditSeverity.INFO,
        "biometric_enrollment_reference", saved.getId().toString(), AuditOutcome.SUCCESS,
        "status " + request.enrolmentStatus());
    return IdentityMapper.toResponse(saved);
  }

  // ---------------------------------------------------------------- helpers

  private static void requireApplicant(CurrentUser user) {
    if (!user.isApplicant()) {
      throw new ForbiddenException("Only an applicant can do this");
    }
  }

  private static void requirePasscodeShape(String passcode) {
    if (passcode == null || !PASSCODE.matcher(passcode).matches()) {
      throw new ValidationException("The passcode is not valid",
          List.of(new FieldViolation("passcode", "INVALID", "Use 6 to 12 digits")));
    }
  }

  private static String blankToNull(String value) {
    return value == null || value.isBlank() ? null : value.trim();
  }

  private static String hash(String value) {
    return TokenHasher.sha256Hex(value);
  }

  private Instant now() {
    return Instant.now(clock).truncatedTo(ChronoUnit.MILLIS);
  }
}
