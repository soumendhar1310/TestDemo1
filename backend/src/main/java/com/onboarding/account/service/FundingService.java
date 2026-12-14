package com.onboarding.account.service;

import com.onboarding.account.dto.common.FieldViolation;
import com.onboarding.account.dto.common.IdempotencyOutcome;
import com.onboarding.account.dto.payee.FundingOutcome;
import com.onboarding.account.dto.payee.FundingSourceResponse;
import com.onboarding.account.dto.payee.SubmitFundingRequest;
import com.onboarding.account.exception.ApiException;
import com.onboarding.account.exception.ValidationException;
import com.onboarding.account.model.ActorType;
import com.onboarding.account.model.AuditOutcome;
import com.onboarding.account.model.AuditSeverity;
import com.onboarding.account.model.FundingSource;
import com.onboarding.account.repository.FundingSourceRepository;
import com.onboarding.account.repository.PayeeLinkRepository;
import com.onboarding.account.security.CurrentUser;
import com.onboarding.account.util.TokenHasher;
import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Funding intent from a linked payee. It is recorded evidence, not an opening gate. */
@Service
public class FundingService {

  static final String OPERATION = "submitFunding";
  public static final String PAYEE_NOT_LINKED = "PAYEE_NOT_LINKED";

  private final ApplicationAccess access;
  private final PayeeLinkRepository links;
  private final FundingSourceRepository funding;
  private final IdempotencyService idempotency;
  private final AuditService audit;
  private final Clock clock;

  public FundingService(ApplicationAccess access, PayeeLinkRepository links, FundingSourceRepository funding,
      IdempotencyService idempotency, AuditService audit, Clock clock) {
    this.access = access;
    this.links = links;
    this.funding = funding;
    this.idempotency = idempotency;
    this.audit = audit;
    this.clock = clock;
  }

  @Transactional
  public FundingOutcome submitFunding(UUID applicationId, CurrentUser user, String idempotencyKey,
      SubmitFundingRequest request) {
    access.owned(applicationId, user);
    String principal = "user:" + user.userId();
    IdempotencyOutcome replay = idempotency.begin(OPERATION, principal, idempotencyKey,
        TokenHasher.sha256Hex(applicationId + "|" + request.amountMinor() + "|" + request.currencyCode() + "|"
            + request.paymentReference()), applicationId);
    if (replay.replay()) {
      return new FundingOutcome(toResponse(funding.findById(UUID.fromString(replay.responseReference())).orElseThrow()),
          true);
    }
    if (links.findByApplicationId(applicationId).isEmpty()) {
      throw new ApiException(409, PAYEE_NOT_LINKED, "Link a payee before adding funding");
    }
    if (!request.currencyCode().matches("[A-Z]{3}")) {
      throw new ValidationException("The currency is not valid", List.of(
          new FieldViolation("currencyCode", "INVALID", "Use a three-letter currency code such as GBP")));
    }
    FundingSource saved = funding.saveAndFlush(new FundingSource(UUID.randomUUID(), applicationId,
        request.amountMinor(), request.currencyCode(), request.paymentReference(),
        Instant.now(clock).truncatedTo(ChronoUnit.MILLIS)));
    audit.record(ActorType.APPLICANT, user.principalId().toString(), "FUNDING_SUPPLIED", AuditSeverity.INFO,
        "funding_source", saved.getId().toString(), AuditOutcome.SUCCESS, null);
    idempotency.complete(OPERATION, principal, idempotencyKey, 201, saved.getId().toString());
    return new FundingOutcome(toResponse(saved), false);
  }

  private static FundingSourceResponse toResponse(FundingSource f) {
    return new FundingSourceResponse(f.getId(), f.getApplicationId(), f.getSourceType(), f.getAmountMinor(),
        f.getCurrencyCode(), f.getPaymentReference(), f.getFundingStatus(), f.getSuppliedAt(), f.getConfirmedAt());
  }
}
