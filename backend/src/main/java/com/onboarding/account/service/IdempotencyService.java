package com.onboarding.account.service;

import com.onboarding.account.dto.common.IdempotencyOutcome;
import com.onboarding.account.exception.ApiException;
import com.onboarding.account.exception.ConflictException;
import com.onboarding.account.model.IdempotencyRecord;
import com.onboarding.account.model.RecordState;
import com.onboarding.account.repository.IdempotencyRecordRepository;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Retriable writes carry an {@code Idempotency-Key}. The same key with the same request replays the stored
 * result; the same key with a different request is rejected.
 */
@Service
public class IdempotencyService {

  public static final String KEY_REUSED = "IDEMPOTENCY_KEY_REUSED";
  public static final String IN_PROGRESS = "IDEMPOTENCY_IN_PROGRESS";

  private final IdempotencyRecordRepository repository;
  private final PolicyService policies;
  private final Clock clock;

  public IdempotencyService(IdempotencyRecordRepository repository, PolicyService policies, Clock clock) {
    this.repository = repository;
    this.policies = policies;
    this.clock = clock;
  }

  /** Call in the same transaction as the write it protects. */
  @Transactional
  public IdempotencyOutcome begin(String operation, String principalReference, String key, String requestHash,
      UUID applicationId) {
    Instant now = Instant.now(clock).truncatedTo(ChronoUnit.MILLIS);
    Optional<IdempotencyRecord> existing =
        repository.findByOperationNameAndPrincipalReferenceAndIdempotencyKey(operation, principalReference, key);
    if (existing.isPresent() && existing.get().getExpiresAt().isAfter(now)) {
      IdempotencyRecord record = existing.get();
      if (!record.getRequestHash().equals(requestHash)) {
        throw new ApiException(409, KEY_REUSED, "The idempotency key was already used for a different request");
      }
      if (record.getRecordState() == RecordState.COMPLETED) {
        return IdempotencyOutcome.replayOf(record.getResponseStatus(), record.getResponseReference());
      }
      throw new ConflictException("A request with this idempotency key is still in progress");
    }
    existing.ifPresent(repository::delete);
    existing.ifPresent(r -> repository.flush());
    int hours = policies.getInt(PolicyService.IDEMPOTENCY_RETENTION_HOURS);
    repository.save(new IdempotencyRecord(UUID.randomUUID(), key, operation, principalReference, requestHash,
        applicationId, now.plus(Duration.ofHours(hours))));
    return IdempotencyOutcome.proceed();
  }

  /** Frees a key whose operation did not finish, so the same request can be retried. */
  @Transactional
  public void release(String operation, String principalReference, String key) {
    repository.findByOperationNameAndPrincipalReferenceAndIdempotencyKey(operation, principalReference, key)
        .filter(r -> r.getRecordState() != RecordState.COMPLETED).ifPresent(repository::delete);
  }

  @Transactional
  public void complete(String operation, String principalReference, String key, int status, String reference) {
    repository.findByOperationNameAndPrincipalReferenceAndIdempotencyKey(operation, principalReference, key)
        .ifPresent(r -> r.complete(status, reference));
  }
}
