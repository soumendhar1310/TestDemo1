package com.onboarding.account.service;

import com.onboarding.account.dto.application.ApplicationPageRequest;
import com.onboarding.account.dto.application.ApplicationResponse;
import com.onboarding.account.dto.application.RegistrationInput;
import com.onboarding.account.dto.application.StartApplicationRequest;
import com.onboarding.account.dto.application.StartApplicationResponse;
import com.onboarding.account.dto.application.StartOutcome;
import com.onboarding.account.dto.auth.LoginResponse;
import com.onboarding.account.dto.common.IdempotencyOutcome;
import com.onboarding.account.dto.common.PageResponse;
import com.onboarding.account.dto.event.RecordEventCommand;
import com.onboarding.account.exception.ApiException;
import com.onboarding.account.exception.ConflictException;
import com.onboarding.account.exception.ForbiddenException;
import com.onboarding.account.exception.NotFoundException;
import com.onboarding.account.exception.RateLimitedException;
import com.onboarding.account.exception.UnauthenticatedException;
import com.onboarding.account.mapper.ApplicationMapper;
import com.onboarding.account.model.ActorType;
import com.onboarding.account.model.Application;
import com.onboarding.account.model.EventName;
import com.onboarding.account.model.LifecycleState;
import com.onboarding.account.model.LoginOutcome;
import com.onboarding.account.model.OnboardingRole;
import com.onboarding.account.model.Product;
import com.onboarding.account.model.UserCredential;
import com.onboarding.account.repository.ApplicantRepository;
import com.onboarding.account.repository.ApplicationRepository;
import com.onboarding.account.repository.ProductRepository;
import com.onboarding.account.repository.UserCredentialRepository;
import com.onboarding.account.security.CurrentUser;
import com.onboarding.account.security.LoginRateLimiter;
import com.onboarding.account.util.TokenHasher;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;
import org.springframework.dao.DataAccessException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Start, restore, resume and read applications (FR-001, Algorithm A). Writes run in explicit transactions so a
 * {@code uq_application_active} race can be retried as a restore after the losing transaction rolls back.
 */
@Service
public class ApplicationService {

  static final String OP_START = "startApplication";
  private static final SecureRandom RANDOM = new SecureRandom();

  private final ApplicationRepository applications;
  private final ProductRepository products;
  private final ApplicantRepository applicants;
  private final UserCredentialRepository credentials;
  private final ApplicantService applicantService;
  private final UserAccountService accounts;
  private final AuthService auth;
  private final ApplicationEventService events;
  private final IdempotencyService idempotency;
  private final PolicyService policies;
  private final LoginRateLimiter limiter;
  private final ApplicationAccess access;
  private final PagingService paging;
  private final Clock clock;
  private final TransactionTemplate tx;
  private final TransactionTemplate readTx;

  public ApplicationService(ApplicationRepository applications, ProductRepository products,
      ApplicantRepository applicants, UserCredentialRepository credentials, ApplicantService applicantService,
      UserAccountService accounts, AuthService auth, ApplicationEventService events,
      IdempotencyService idempotency, PolicyService policies, LoginRateLimiter limiter, ApplicationAccess access,
      PagingService paging, Clock clock, PlatformTransactionManager txManager) {
    this.applications = applications;
    this.products = products;
    this.applicants = applicants;
    this.credentials = credentials;
    this.applicantService = applicantService;
    this.accounts = accounts;
    this.auth = auth;
    this.events = events;
    this.idempotency = idempotency;
    this.policies = policies;
    this.limiter = limiter;
    this.access = access;
    this.paging = paging;
    this.clock = clock;
    this.tx = new TransactionTemplate(txManager);
    this.readTx = new TransactionTemplate(txManager);
    this.readTx.setReadOnly(true);
  }

  // ---------------------------------------------------------------- start / restore

  /** {@code user} is null for an anonymous caller, who must send {@code registration}. */
  public StartOutcome start(CurrentUser user, StartApplicationRequest request, String idempotencyKey,
      String clientAddress) {
    try {
      return tx.execute(status -> doStart(user, request, idempotencyKey, clientAddress));
    } catch (DataAccessException race) {
      // uq_application_active (or the idempotency record, or the SQLite write lock) lost a race: the winner's row is
      // committed, so run once more and restore it.
      return tx.execute(status -> doStart(user, request, idempotencyKey, clientAddress));
    }
  }

  private StartOutcome doStart(CurrentUser user, StartApplicationRequest request, String key, String address) {
    RegistrationInput registration = request.registration();
    if (registration == null && user == null) {
      throw new UnauthenticatedException("Sign in, or send registration details to start an application");
    }
    if (registration == null && !user.isApplicant()) {
      throw new ForbiddenException("Only an applicant can start an application");
    }
    String email = registration == null ? null : normalise(registration.email());
    String principalRef = registration == null ? "user:" + user.userId() : "reg:" + TokenHasher.sha256Hex(email);
    String requestHash = TokenHasher.sha256Hex(request.productId() + "|" + (email == null ? "" : email));

    IdempotencyOutcome outcome = idempotency.begin(OP_START, principalRef, key, requestHash, null);
    if (outcome.replay()) {
      return replay(outcome, registration, email, user, address);
    }
    Product product = products.findById(request.productId()).filter(Product::isActive)
        .orElseThrow(() -> new NotFoundException("Product not found"));

    UUID applicantId;
    UserCredential newCredential = null;
    if (registration != null) {
      if (applicants.findByEmail(email).isPresent() || accounts.loginExists(email)) {
        throw new ApiException(409, "DUPLICATE_APPLICANT", "An account already exists for this email; sign in instead");
      }
      applicantId = applicantService.create(registration.givenName().trim(), registration.familyName().trim(),
          email, null);
      newCredential = accounts.createApplicantLogin(email, applicantId, registration.password());
    } else {
      applicantId = user.principalId();
    }

    Optional<Application> existing = applications.findByApplicantIdAndProductIdAndActiveMarker(applicantId,
        product.getId(), Application.ACTIVE);
    boolean created = existing.isEmpty();
    Application application = existing.orElseGet(() -> createApplication(applicantId, product.getId(),
        generateReference(), ActorType.APPLICANT, applicantId.toString()));
    LoginResponse session = newCredential == null ? null : auth.openSession(newCredential, address);
    StartApplicationResponse body = issueToken(application, !created, session);
    idempotency.complete(OP_START, principalRef, key, created ? 201 : 200, application.getId().toString());
    return new StartOutcome(body, created, false);
  }

  /** A replay returns the same application; the raw token is never stored, so a fresh one is issued. */
  private StartOutcome replay(IdempotencyOutcome outcome, RegistrationInput registration, String email,
      CurrentUser user, String address) {
    UUID applicationId = UUID.fromString(outcome.responseReference());
    Application application = applications.findById(applicationId)
        .orElseThrow(() -> new NotFoundException("Application not found"));
    LoginResponse session = null;
    if (registration != null) {
      UserCredential credential = credentials.findByLoginName(email).filter(UserCredential::isActive)
          .filter(c -> accounts.matches(registration.password(), c.getPasswordHash()))
          .orElseThrow(() -> new UnauthenticatedException("Invalid login name or password"));
      session = auth.openSession(credential, address);
    } else if (user == null || !application.getApplicantId().equals(user.principalId())) {
      throw new ForbiddenException("You do not have access to this application");
    }
    return new StartOutcome(issueToken(application, outcome.responseStatus() != 201, session), false, true);
  }

  /** Seeding and tests: the application a persona has in progress for a product, creating it when absent. */
  public ApplicationResponse startFor(UUID applicantId, UUID productId, String reference) {
    return tx.execute(status -> {
      Application application = applications.findByApplicationReference(reference)
          .or(() -> applications.findByApplicantIdAndProductIdAndActiveMarker(applicantId, productId,
              Application.ACTIVE))
          .orElseGet(() -> createApplication(applicantId, productId, reference, ActorType.SYSTEM, "seed"));
      return ApplicationMapper.toResponse(application);
    });
  }

  private Application createApplication(UUID applicantId, UUID productId, String reference, ActorType actorType,
      String actorId) {
    Instant now = Instant.now(clock).truncatedTo(ChronoUnit.MILLIS);
    Application application = applications.saveAndFlush(Application.start(UUID.randomUUID(), reference, applicantId,
        productId, now, actorId));
    events.record(RecordEventCommand.of(application.getId(), EventName.APPLICATION_STARTED, actorType, actorId));
    return application;
  }

  private StartApplicationResponse issueToken(Application application, boolean restored, LoginResponse session) {
    byte[] bytes = new byte[32];
    RANDOM.nextBytes(bytes);
    String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    Instant expires = policies.findInt(PolicyService.RESUMPTION_TOKEN_TTL_HOURS)
        .map(h -> Instant.now(clock).truncatedTo(ChronoUnit.MILLIS).plus(Duration.ofHours(h))).orElse(null);
    application.issueResumptionToken(TokenHasher.sha256Hex(token), expires);
    applications.saveAndFlush(application);
    return new StartApplicationResponse(ApplicationMapper.toResponse(application), restored, token, expires,
        session);
  }

  private String generateReference() {
    for (int i = 0; i < 5; i++) {
      String reference = String.format(Locale.ROOT, "APP-%08d", RANDOM.nextInt(100_000_000));
      if (applications.findByApplicationReference(reference).isEmpty()) {
        return reference;
      }
    }
    throw new ConflictException("Could not allocate an application reference; retry");
  }

  private static String normalise(String email) {
    return email.trim().toLowerCase(Locale.ROOT);
  }

  // ---------------------------------------------------------------- resume

  /** Public. Rate limited by client address; an unknown and an expired token are indistinguishable. */
  public StartApplicationResponse resume(String resumptionToken, String clientAddress) {
    String pseudoLogin = "resume@" + clientAddress;
    if (limiter.isBlocked(pseudoLogin, clientAddress)) {
      limiter.record(pseudoLogin, clientAddress, LoginOutcome.RATE_LIMITED);
      throw new RateLimitedException("Too many attempts; try again later");
    }
    try {
      StartApplicationResponse response = tx.execute(status -> doResume(resumptionToken, clientAddress));
      limiter.record(pseudoLogin, clientAddress, LoginOutcome.SUCCESS);
      return response;
    } catch (ApiException e) {
      if ("RESUMPTION_TOKEN_INVALID".equals(e.getCode())) {
        limiter.record(pseudoLogin, clientAddress, LoginOutcome.FAILURE);
      }
      throw e;
    }
  }

  private StartApplicationResponse doResume(String token, String address) {
    Instant now = Instant.now(clock).truncatedTo(ChronoUnit.MILLIS);
    Application application = applications.findByResumptionTokenHash(TokenHasher.sha256Hex(token))
        .filter(a -> !a.getLifecycleState().isTerminal())
        .filter(a -> a.getResumptionTokenExpiresAt() == null || a.getResumptionTokenExpiresAt().isAfter(now))
        .orElseThrow(() -> new ApiException(401, "RESUMPTION_TOKEN_INVALID",
            "The resumption link is not valid. Start again or sign in."));
    UserCredential credential = credentials.findByApplicantId(application.getApplicantId())
        .filter(UserCredential::isActive)
        .orElseThrow(() -> new ApiException(401, "RESUMPTION_TOKEN_INVALID",
            "The resumption link is not valid. Start again or sign in."));
    application.resumedAt(now, application.getApplicantId().toString());
    LoginResponse session = auth.openSession(credential, address);
    return issueToken(application, true, session);
  }

  // ---------------------------------------------------------------- reads

  public ApplicationResponse get(UUID id, CurrentUser user) {
    return readTx.execute(status -> ApplicationMapper.toResponse(access.readable(id, user)));
  }

  /** Applicants list their own; an analyst may only resolve explicit {@code ids}. */
  public PageResponse<ApplicationResponse> list(CurrentUser user, ApplicationPageRequest query) {
    return readTx.execute(status -> doList(user, query));
  }

  private PageResponse<ApplicationResponse> doList(CurrentUser user, ApplicationPageRequest q) {
    boolean byIds = q.ids() != null && !q.ids().isEmpty();
    if (user.isAnalyst()) {
      if (!byIds || !user.hasRole(OnboardingRole.ONBOARDING_ANALYST)) {
        throw new ForbiddenException("Analysts may list applications only by ids");
      }
      return batch(applications.findByIdIn(paging.batchIds(q.ids())), q);
    }
    if (!user.isApplicant()) {
      throw new ForbiddenException("Only applicants and analysts may list applications");
    }
    if (byIds) {
      return batch(applications.findByApplicantIdAndIdIn(user.principalId(), paging.batchIds(q.ids())), q);
    }
    var pageable = paging.pageable(q.page(), q.size(), Sort.by("startedAt").descending());
    Page<Application> found = q.lifecycleState() == null
        ? applications.findByApplicantId(user.principalId(), pageable)
        : applications.findByApplicantIdAndLifecycleState(user.principalId(), q.lifecycleState(), pageable);
    return new PageResponse<>(found.getContent().stream().map(ApplicationMapper::toResponse).toList(),
        found.getNumber(), found.getSize(), found.getTotalElements());
  }

  private static PageResponse<ApplicationResponse> batch(List<Application> found, ApplicationPageRequest q) {
    LifecycleState state = q.lifecycleState();
    List<ApplicationResponse> items = found.stream()
        .filter(a -> state == null || a.getLifecycleState() == state)
        .map(ApplicationMapper::toResponse).toList();
    return new PageResponse<>(items, 0, Math.max(items.size(), 1), items.size());
  }
}
