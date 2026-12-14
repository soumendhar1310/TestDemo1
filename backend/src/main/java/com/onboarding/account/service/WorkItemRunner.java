package com.onboarding.account.service;

import com.onboarding.account.config.AppProperties;
import com.onboarding.account.dto.work.WorkClaim;
import com.onboarding.account.event.EventBus;
import com.onboarding.account.model.WorkType;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.Executor;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.ConcurrencyFailureException;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Polls for due work items and runs them on a bounded executor through the handler for their type. */
@Component
public class WorkItemRunner {

  private static final Logger LOG = LoggerFactory.getLogger(WorkItemRunner.class);
  private static final int BATCH = 20;

  private final WorkItemService service;
  private final Map<WorkType, WorkItemHandler> handlers = new EnumMap<>(WorkType.class);
  private final Executor executor;
  private final ThreadPoolExecutor ownedPool;
  private final EventBus eventBus;
  private final String workerId = "worker-" + UUID.randomUUID().toString().substring(0, 8);

  @Autowired
  public WorkItemRunner(WorkItemService service, List<WorkItemHandler> handlerList, AppProperties properties,
      EventBus eventBus) {
    this(service, handlerList, eventBus, boundedPool(properties), true);
  }

  /** Test seam: supply any executor (for example a direct one). */
  public WorkItemRunner(WorkItemService service, List<WorkItemHandler> handlerList, EventBus eventBus,
      Executor executor) {
    this(service, handlerList, eventBus, executor, false);
  }

  private WorkItemRunner(WorkItemService service, List<WorkItemHandler> handlerList, EventBus eventBus,
      Executor executor, boolean owned) {
    this.service = service;
    this.eventBus = eventBus;
    this.executor = executor;
    this.ownedPool = owned ? (ThreadPoolExecutor) executor : null;
    for (WorkItemHandler h : handlerList) {
      if (handlers.put(h.workType(), h) != null) {
        throw new IllegalStateException("Two handlers registered for " + h.workType());
      }
    }
  }

  private static ThreadPoolExecutor boundedPool(AppProperties properties) {
    AppProperties.WorkItems cfg = properties.workItems();
    ThreadPoolExecutor pool = new ThreadPoolExecutor(cfg.workers(), cfg.workers(), 30, TimeUnit.SECONDS,
        new ArrayBlockingQueue<>(cfg.queueCapacity()), new ThreadPoolExecutor.AbortPolicy());
    pool.setThreadFactory(r -> Thread.ofPlatform().name("work-item-", 0).daemon(true).unstarted(r));
    return pool;
  }

  @PostConstruct
  void subscribe() {
    eventBus.subscribe(e -> wake());
  }

  @PreDestroy
  void shutdown() {
    if (ownedPool != null) {
      ownedPool.shutdown();
    }
  }

  @Scheduled(initialDelayString = "${app.work-items.poll-interval-ms:2000}",
      fixedDelayString = "${app.work-items.poll-interval-ms:2000}")
  void poll() {
    wake();
  }

  /** Submits one drain of the due items to the executor; a full queue is fine, the next poll picks them up. */
  void wake() {
    try {
      executor.execute(this::runDueNow);
    } catch (RejectedExecutionException e) {
      LOG.debug("Work item executor is saturated; the next poll will retry");
    }
  }

  /** Claims and processes due items on the calling thread. Returns how many were processed. */
  public int runDueNow() {
    int processed = 0;
    for (UUID id : service.dueIds(BATCH)) {
      Optional<WorkClaim> claim = tryClaim(id);
      if (claim.isPresent()) {
        process(claim.get());
        processed++;
      }
    }
    return processed;
  }

  private Optional<WorkClaim> tryClaim(UUID id) {
    try {
      return service.claim(id, workerId);
    } catch (ConcurrencyFailureException e) {
      // optimistic version clash or a busy SQLite writer: another worker has the item
      return Optional.empty();
    }
  }

  private void process(WorkClaim claim) {
    MDC.put("correlationId", claim.correlationId());
    try {
      WorkItemHandler handler = handlers.get(claim.workType());
      if (handler == null) {
        settle(() -> service.fail(claim.id(), "NO_HANDLER"));
        return;
      }
      try {
        handler.handle(claim);
        settle(() -> service.complete(claim.id()));
      } catch (RuntimeException e) {
        LOG.warn("Work item {} of type {} failed on attempt {}: {}", claim.id(), claim.workType(),
            claim.attemptCount(), e.getClass().getSimpleName());
        settle(() -> service.failed(claim.id(), e.getClass().getSimpleName()));
      }
    } finally {
      MDC.remove("correlationId");
    }
  }

  /** Retries a bookkeeping write a few times when SQLite's single writer is busy. */
  private static void settle(Runnable write) {
    for (int attempt = 1; ; attempt++) {
      try {
        write.run();
        return;
      } catch (ConcurrencyFailureException e) {
        if (attempt >= 5) {
          LOG.warn("Could not record work item outcome after {} attempts; it will be reclaimed", attempt);
          return;
        }
        try {
          Thread.sleep(25L * attempt);
        } catch (InterruptedException ie) {
          Thread.currentThread().interrupt();
          return;
        }
      }
    }
  }
}
