package com.onboarding.account.service;

import com.onboarding.account.adapter.CopPort;
import com.onboarding.account.dto.common.IdempotencyOutcome;
import com.onboarding.account.dto.common.PageResponse;
import com.onboarding.account.dto.payee.CopResultResponse;
import com.onboarding.account.dto.payee.PayeeOutcome;
import com.onboarding.account.dto.payee.PayeeResponse;
import com.onboarding.account.dto.payee.SubmitPayeeRequest;
import com.onboarding.account.dto.payee.SubmitPayeeResponse;
import com.onboarding.account.exception.ApiException;
import com.onboarding.account.exception.DependencyUnavailableException;
import com.onboarding.account.model.ActorType;
import com.onboarding.account.model.Application;
import com.onboarding.account.model.AuditOutcome;
import com.onboarding.account.model.AuditSeverity;
import com.onboarding.account.model.ConfirmationOfPayeeResult;
import com.onboarding.account.model.CopMatch;
import com.onboarding.account.model.CopResultStatus;
import com.onboarding.account.model.LifecycleState;
import com.onboarding.account.model.PayeeDetails;
import com.onboarding.account.model.PayeeLink;
import com.onboarding.account.repository.ApplicantRepository;
import com.onboarding.account.repository.ConfirmationOfPayeeResultRepository;
import com.onboarding.account.repository.PayeeDetailsRepository;
import com.onboarding.account.repository.PayeeLinkRepository;
import com.onboarding.account.security.CurrentUser;
import com.onboarding.account.util.CorrelationContext;
import com.onboarding.account.util.TokenHasher;
import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Payee submission: store (masked), check with Confirmation of Payee, record the result, and only then link, and
 * only for a RECORDED MATCH. The gateway call runs outside any transaction so an outage still leaves the
 * UNAVAILABLE result committed before the 503.
 */
@Service
public class PayeeService {

  static final String OPERATION = "submitPayee";

  private final ApplicationAccess access;
  private final ApplicantRepository applicants;
  private final PayeeDetailsRepository payees;
  private final ConfirmationOfPayeeResultRepository results;
  private final PayeeLinkRepository links;
  private final CopClient cop;
  private final IdempotencyService idempotency;
  private final PagingService paging;
  private final AuditService audit;
  private final Clock clock;
  private final TransactionTemplate tx;

  public PayeeService(ApplicationAccess access, ApplicantRepository applicants, PayeeDetailsRepository payees,
      ConfirmationOfPayeeResultRepository results, PayeeLinkRepository links, CopClient cop,
      IdempotencyService idempotency, PagingService paging, AuditService audit, Clock clock,
      PlatformTransactionManager transactionManager) {
    this.access = access;
    this.applicants = applicants;
    this.payees = payees;
    this.results = results;
    this.links = links;
    this.cop = cop;
    this.idempotency = idempotency;
    this.paging = paging;
    this.audit = audit;
    this.clock = clock;
    this.tx = new TransactionTemplate(transactionManager);
  }

  private record Stored(UUID payeeId, String holderName, boolean replayed) {}

  public PayeeOutcome submitPayee(UUID applicationId, CurrentUser user, String idempotencyKey,
      SubmitPayeeRequest request) {
    String principal = "user:" + user.userId();
    String account = request.accountValue().replaceAll("\\s+", "");
    Stored stored = tx.execute(status -> {
      Application application = access.owned(applicationId, user);
      IdempotencyOutcome replay = idempotency.begin(OPERATION, principal, idempotencyKey,
          TokenHasher.sha256Hex(applicationId + "|" + request.payeeName().trim() + "|" + account), applicationId);
      if (replay.replay()) {
        return new Stored(UUID.fromString(replay.responseReference()), null, true);
      }
      if (application.getLifecycleState() != LifecycleState.APPROVED) {
        throw new ApiException(409, LifecycleStateMachine.INVALID_STATE_TRANSITION,
            "A payee can be added once the application is approved");
      }
      PayeeDetails payee = payees.saveAndFlush(new PayeeDetails(UUID.randomUUID(), applicationId,
          request.payeeName().trim(), TokenHasher.sha256Hex(account), mask(account), now()));
      String holder = applicants.findById(application.getApplicantId())
          .map(a -> a.getGivenName() + " " + a.getFamilyName()).orElse("");
      return new Stored(payee.getId(), holder, false);
    });
    if (stored.replayed()) {
      return new PayeeOutcome(tx.execute(s -> response(payees.findById(stored.payeeId()).orElseThrow())), true);
    }
    CopPort.CopResult checked = null;
    try {
      checked = cop.check(new CopPort.CopRequest(applicationId, request.payeeName().trim(), account,
          stored.holderName()));
    } catch (DependencyUnavailableException e) {
      tx.executeWithoutResult(s -> {
        recordResult(stored.payeeId(), CopResultStatus.UNAVAILABLE, CopMatch.NOT_CHECKED, null);
        idempotency.release(OPERATION, principal, idempotencyKey);
      });
      throw e;
    }
    CopPort.CopResult result = checked;
    SubmitPayeeResponse body = tx.execute(s -> {
      CopMatch match = CopMatch.valueOf(result.classification().name());
      ConfirmationOfPayeeResult recorded = recordResult(stored.payeeId(), CopResultStatus.RECORDED, match,
          result.providerReference());
      PayeeDetails payee = payees.findById(stored.payeeId()).orElseThrow();
      payee.checked(result.providerReference());
      if (match == CopMatch.MATCH) {
        links.saveAndFlush(new PayeeLink(UUID.randomUUID(), applicationId, payee.getId(), recorded.getId(), now()));
        payee.linked();
      }
      payees.saveAndFlush(payee);
      audit.record(ActorType.APPLICANT, user.principalId().toString(), "PAYEE_CHECKED", AuditSeverity.INFO,
          "payee_details", payee.getId().toString(), AuditOutcome.SUCCESS, match.name());
      idempotency.complete(OPERATION, principal, idempotencyKey, 201, payee.getId().toString());
      return response(payee);
    });
    return new PayeeOutcome(body, false);
  }

  public PageResponse<PayeeResponse> list(UUID applicationId, List<UUID> ids, CurrentUser user, Integer page,
      Integer size) {
    return tx.execute(s -> {
      access.readable(applicationId, user);
      List<PayeeDetails> found = ids == null || ids.isEmpty() ? payees.findByApplicationIdOrderBySuppliedAtAsc(applicationId)
          : payees.findByApplicationIdAndIdIn(applicationId, paging.batchIds(ids));
      var pageable = paging.pageable(page, size, org.springframework.data.domain.Sort.unsorted());
      int from = Math.min(found.size(), pageable.getPageNumber() * pageable.getPageSize());
      int to = Math.min(found.size(), from + pageable.getPageSize());
      return new PageResponse<>(found.subList(from, to).stream().map(p -> response(p).payee()).toList(),
          pageable.getPageNumber(), pageable.getPageSize(), found.size());
    });
  }

  private ConfirmationOfPayeeResult recordResult(UUID payeeId, CopResultStatus status, CopMatch match, String ref) {
    results.findByPayeeIdAndCurrentMarker(payeeId, ConfirmationOfPayeeResult.CURRENT).ifPresent(old -> {
      old.retire();
      results.saveAndFlush(old);
    });
    return results.saveAndFlush(new ConfirmationOfPayeeResult(UUID.randomUUID(), payeeId, status, match, now(), ref,
        CorrelationContext.current()));
  }

  private SubmitPayeeResponse response(PayeeDetails p) {
    Optional<PayeeLink> link = links.findByPayeeId(p.getId());
    CopResultResponse result = results.findByPayeeIdAndCurrentMarker(p.getId(), ConfirmationOfPayeeResult.CURRENT)
        .map(r -> new CopResultResponse(r.getId(), r.getPayeeId(), r.getResultStatus(), r.getMatchClassification(),
            r.getReturnedAt(), r.getProviderReference())).orElse(null);
    PayeeResponse payee = new PayeeResponse(p.getId(), p.getApplicationId(), p.getPayeeName(),
        p.getMaskedAccountValue(), p.getPayeeStatus(), p.getSuppliedAt(), link.isPresent(),
        link.map(PayeeLink::getLinkedAt).orElse(null), result);
    return new SubmitPayeeResponse(payee, link.isPresent());
  }

  /** Only the last four characters stay readable. */
  static String mask(String account) {
    int keep = Math.min(4, account.length());
    return "****" + account.substring(account.length() - keep);
  }

  private Instant now() {
    return Instant.now(clock).truncatedTo(ChronoUnit.MILLIS);
  }
}
