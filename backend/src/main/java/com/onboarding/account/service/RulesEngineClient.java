package com.onboarding.account.service;

import com.onboarding.account.adapter.RulesEnginePort;
import com.onboarding.account.exception.DependencyUnavailableException;
import jakarta.annotation.PreDestroy;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.function.Supplier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/** Calls the rules engine synchronously but bounded by policy {@code adapter.timeout.rules_engine.ms}. */
@Component
public class RulesEngineClient {

  private static final Logger LOG = LoggerFactory.getLogger(RulesEngineClient.class);

  private final PolicyService policies;
  private final ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor();

  public RulesEngineClient(PolicyService policies) {
    this.policies = policies;
  }

  public RulesEnginePort.Requirements requirements(RulesEnginePort port, com.onboarding.account.model.ProductType type,
      String rulesetLabel) {
    return bounded(() -> port.requirements(type, rulesetLabel));
  }

  public RulesEnginePort.AssessmentResult assess(RulesEnginePort port, RulesEnginePort.AssessmentRequest request) {
    return bounded(() -> port.assess(request));
  }

  private <T> T bounded(Supplier<T> call) {
    int timeoutMs = policies.getInt(PolicyService.RULES_ENGINE_TIMEOUT_MS);
    Future<T> future = executor.submit(call::get);
    try {
      return future.get(timeoutMs, TimeUnit.MILLISECONDS);
    } catch (TimeoutException e) {
      future.cancel(true);
      LOG.warn("Rules engine did not answer within {} ms", timeoutMs);
      throw new DependencyUnavailableException("The eligibility service did not answer in time");
    } catch (InterruptedException e) {
      future.cancel(true);
      Thread.currentThread().interrupt();
      throw new DependencyUnavailableException("The eligibility service was interrupted");
    } catch (ExecutionException e) {
      LOG.warn("Rules engine call failed: {}", e.getCause() == null ? "unknown" : e.getCause().getClass().getSimpleName());
      throw new DependencyUnavailableException("The eligibility service is unavailable");
    }
  }

  @PreDestroy
  void shutdown() {
    executor.shutdownNow();
  }
}
