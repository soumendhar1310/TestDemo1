package com.onboarding.account.service;

import com.onboarding.account.dto.common.FieldViolation;
import com.onboarding.account.dto.common.IdempotencyOutcome;
import com.onboarding.account.dto.terms.AcceptTermsRequest;
import com.onboarding.account.dto.terms.ConsentEvidenceResponse;
import com.onboarding.account.dto.terms.ConsentOutcome;
import com.onboarding.account.dto.terms.ConsentRecordResponse;
import com.onboarding.account.exception.ApiException;
import com.onboarding.account.exception.ValidationException;
import com.onboarding.account.model.AcceptanceOutcome;
import com.onboarding.account.model.ActorType;
import com.onboarding.account.model.Application;
import com.onboarding.account.model.AuditOutcome;
import com.onboarding.account.model.AuditSeverity;
import com.onboarding.account.model.ConsentDisclosureEvidence;
import com.onboarding.account.model.ConsentRecord;
import com.onboarding.account.model.LifecycleState;
import com.onboarding.account.model.ProductTermsDisclosure;
import com.onboarding.account.model.ProductTermsVersion;
import com.onboarding.account.repository.ConsentDisclosureEvidenceRepository;
import com.onboarding.account.repository.ConsentRecordRepository;
import com.onboarding.account.repository.ProductTermsDisclosureRepository;
import com.onboarding.account.security.CurrentUser;
import com.onboarding.account.util.CorrelationContext;
import com.onboarding.account.util.TokenHasher;
import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Records acceptance of the current terms and disclosures. Marketing is stored apart and never gates anything. */
@Service
public class ConsentService {

  static final String OPERATION = "acceptTerms";
  public static final String TERMS_VERSION_NOT_CURRENT = "TERMS_VERSION_NOT_CURRENT";

  private final ApplicationAccess access;
  private final TermsService terms;
  private final ProductTermsDisclosureRepository termsDisclosures;
  private final ConsentRecordRepository consents;
  private final ConsentDisclosureEvidenceRepository evidence;
  private final IdempotencyService idempotency;
  private final AuditService audit;
  private final Clock clock;

  public ConsentService(ApplicationAccess access, TermsService terms,
      ProductTermsDisclosureRepository termsDisclosures, ConsentRecordRepository consents,
      ConsentDisclosureEvidenceRepository evidence, IdempotencyService idempotency, AuditService audit, Clock clock) {
    this.access = access;
    this.terms = terms;
    this.termsDisclosures = termsDisclosures;
    this.consents = consents;
    this.evidence = evidence;
    this.idempotency = idempotency;
    this.audit = audit;
    this.clock = clock;
  }

  @Transactional
  public ConsentOutcome acceptTerms(UUID applicationId, CurrentUser user, String idempotencyKey,
      AcceptTermsRequest request) {
    Application application = access.owned(applicationId, user);
    String principal = "user:" + user.userId();
    IdempotencyOutcome replay = idempotency.begin(OPERATION, principal, idempotencyKey, hash(applicationId, request),
        applicationId);
    if (replay.replay()) {
      ConsentRecord stored = consents.findById(UUID.fromString(replay.responseReference())).orElseThrow();
      return new ConsentOutcome(toResponse(stored), true);
    }
    if (application.getLifecycleState() != LifecycleState.APPROVED) {
      throw new ApiException(409, LifecycleStateMachine.INVALID_STATE_TRANSITION,
          "Terms can be accepted once the application is approved");
    }
    ProductTermsVersion current = terms.current(application.getProductId());
    if (!current.getId().equals(request.termsVersionId())) {
      throw new ApiException(409, TERMS_VERSION_NOT_CURRENT,
          "The terms have changed; read the current terms and accept them again");
    }
    if (!Boolean.TRUE.equals(request.termsAccepted())) {
      throw new ValidationException("The terms must be accepted", List.of(
          new FieldViolation("termsAccepted", "REQUIRED", "Accept the terms to continue")));
    }
    List<ProductTermsDisclosure> offered = termsDisclosures.findByTermsVersionIdOrderByDisplayOrderAsc(current.getId());
    Set<UUID> offeredIds = offered.stream().map(ProductTermsDisclosure::getDisclosureVersionId)
        .collect(Collectors.toSet());
    Set<UUID> accepted = new HashSet<>(request.acceptedDisclosureVersionIds());
    List<FieldViolation> errors = new ArrayList<>();
    for (ProductTermsDisclosure d : offered) {
      if (d.isRequired() && !accepted.contains(d.getDisclosureVersionId())) {
        errors.add(new FieldViolation("acceptedDisclosureVersionIds", "REQUIRED",
            "Every required disclosure must be accepted"));
        break;
      }
    }
    if (!offeredIds.containsAll(accepted)) {
      errors.add(new FieldViolation("acceptedDisclosureVersionIds", "INVALID",
          "A disclosure is not part of these terms"));
    }
    if (!errors.isEmpty()) {
      throw new ValidationException("The acceptance is not complete", errors);
    }
    Instant now = Instant.now(clock).truncatedTo(ChronoUnit.MILLIS);
    consents.findByApplicationIdAndCurrentMarker(applicationId, ConsentRecord.CURRENT).ifPresent(old -> {
      old.retire();
      consents.saveAndFlush(old);
    });
    ConsentRecord saved = consents.saveAndFlush(new ConsentRecord(UUID.randomUUID(), applicationId, current.getId(),
        now, true, Boolean.TRUE.equals(request.marketingOptIn()), request.channel(), hash(applicationId, request),
        CorrelationContext.current()));
    for (ProductTermsDisclosure d : offered) {
      if (accepted.contains(d.getDisclosureVersionId())) {
        evidence.save(new ConsentDisclosureEvidence(UUID.randomUUID(), saved.getId(), d.getDisclosureVersionId(), now,
            now, AcceptanceOutcome.ACCEPTED, "consent:" + saved.getId()));
      }
    }
    audit.record(ActorType.APPLICANT, user.principalId().toString(), "TERMS_ACCEPTED", AuditSeverity.INFO,
        "consent_record", saved.getId().toString(), AuditOutcome.SUCCESS, null);
    idempotency.complete(OPERATION, principal, idempotencyKey, 201, saved.getId().toString());
    return new ConsentOutcome(toResponse(saved), false);
  }

  private ConsentRecordResponse toResponse(ConsentRecord c) {
    List<ConsentEvidenceResponse> rows = evidence.findByConsentIdOrderByPresentedAtAsc(c.getId()).stream()
        .map(e -> new ConsentEvidenceResponse(e.getId(), e.getDisclosureVersionId(), e.getPresentedAt(),
            e.getAcceptedAt(), e.getAcceptanceOutcome())).toList();
    return new ConsentRecordResponse(c.getId(), c.getApplicationId(), c.getTermsVersionId(), c.getConsentedAt(),
        c.isTermsAccepted(), c.isMarketingOptIn(), c.getChannel(), rows);
  }

  private static String hash(UUID applicationId, AcceptTermsRequest r) {
    String ids = r.acceptedDisclosureVersionIds().stream().map(UUID::toString).sorted()
        .collect(Collectors.joining(","));
    return TokenHasher.sha256Hex(applicationId + "|" + r.termsVersionId() + "|" + r.termsAccepted() + "|" + ids + "|"
        + r.marketingOptIn() + "|" + r.channel());
  }
}
