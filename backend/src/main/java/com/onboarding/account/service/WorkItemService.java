package com.onboarding.account.service;

import com.onboarding.account.config.AppProperties;
import com.onboarding.account.dto.work.EnqueueWorkCommand;
import com.onboarding.account.dto.work.WorkClaim;
import com.onboarding.account.dto.work.WorkItemResponse;
import com.onboarding.account.exception.NotFoundException;
import com.onboarding.account.mapper.WorkItemMapper;
import com.onboarding.account.model.WorkItem;
import com.onboarding.account.model.WorkStatus;
import com.onboarding.account.repository.WorkItemRepository;
import com.onboarding.account.util.CorrelationContext;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Durable work queue: enqueue, claim by optimistic version, complete, retry with backoff, fail. */
@Service
public class WorkItemService {

  private static final long MAX_BACKOFF_SECONDS = 3600;

  private final WorkItemRepository repository;
  private final PolicyService policies;
  private final AppProperties properties;
  private final Clock clock;

  public WorkItemService(WorkItemRepository repository, PolicyService policies, AppProperties properties,
      Clock clock) {
    this.repository = repository;
    this.policies = policies;
    this.properties = properties;
    this.clock = clock;
  }

  private Instant now() {
    return Instant.now(clock).truncatedTo(ChronoUnit.MILLIS);
  }

  /** Idempotent on (work type, idempotency key): a repeat returns the existing item. */
  @Transactional
  public WorkItemResponse enqueue(EnqueueWorkCommand command) {
    Optional<WorkItem> existing =
        repository.findByWorkTypeAndIdempotencyKey(command.workType(), command.idempotencyKey());
    if (existing.isPresent()) {
      return WorkItemMapper.toResponse(existing.get());
    }
    int maxAttempts = policies.getInt(PolicyService.WORK_ITEM_MAX_ATTEMPTS);
    WorkItem item = new WorkItem(UUID.randomUUID(), command.workType(), command.applicationId(),
        command.referralCaseId(), command.applicationEventId(), command.idempotencyKey(), maxAttempts, now(),
        command.payloadReference(), CorrelationContext.current());
    return WorkItemMapper.toResponse(repository.save(item));
  }

  @Transactional(readOnly = true)
  public WorkItemResponse get(UUID id) {
    return repository.findById(id).map(WorkItemMapper::toResponse)
        .orElseThrow(() -> new NotFoundException("Work item not found"));
  }

  @Transactional(readOnly = true)
  public List<UUID> dueIds(int limit) {
    Instant now = now();
    Instant staleBefore = now.minusSeconds(properties.workItems().claimTimeoutSeconds());
    return repository.findDue(List.of(WorkStatus.PENDING, WorkStatus.RETRY_WAIT), WorkStatus.CLAIMED, now,
        staleBefore, PageRequest.of(0, limit)).stream().map(WorkItem::getId).toList();
  }

  /**
   * Claims the item for {@code worker}. A concurrent claim fails with an optimistic locking exception that the
   * caller treats as "someone else has it".
   */
  @Transactional
  public Optional<WorkClaim> claim(UUID id, String worker) {
    Instant now = now();
    Instant staleBefore = now.minusSeconds(properties.workItems().claimTimeoutSeconds());
    return repository.findById(id).filter(w -> w.isDue(now, staleBefore)).map(w -> {
      w.claim(worker, now);
      repository.flush();
      return WorkItemMapper.toClaim(w);
    });
  }

  @Transactional
  public void complete(UUID id) {
    repository.findById(id).ifPresent(w -> w.complete(now()));
  }

  /** Retries with exponential backoff, or marks FAILED once attempts are exhausted. */
  @Transactional
  public void failed(UUID id, String errorCode) {
    repository.findById(id).ifPresent(w -> {
      String code = errorCode == null ? "ERROR" : errorCode.substring(0, Math.min(60, errorCode.length()));
      if (w.getAttemptCount() >= w.getMaxAttempts()) {
        w.fail(code);
        return;
      }
      long base = policies.getInt(PolicyService.WORK_ITEM_BACKOFF_SECONDS);
      long delay = Math.min(MAX_BACKOFF_SECONDS, base * (1L << Math.min(w.getAttemptCount() - 1, 10)));
      w.retryAt(now().plus(Duration.ofSeconds(Math.max(delay, 0))), code);
    });
  }

  @Transactional
  public void fail(UUID id, String errorCode) {
    repository.findById(id).ifPresent(w -> w.fail(errorCode));
  }
}
