package com.onboarding.account.service;

import com.onboarding.account.adapter.CopPort;
import com.onboarding.account.exception.DependencyUnavailableException;
import jakarta.annotation.PreDestroy;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/** Calls the Confirmation of Payee port synchronously, bounded by policy {@code adapter.timeout.cop.ms}. */
@Component
public class CopClient {

  private static final Logger LOG = LoggerFactory.getLogger(CopClient.class);

  private final CopPort port;
  private final PolicyService policies;
  private final ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor();

  public CopClient(CopPort port, PolicyService policies) {
    this.port = port;
    this.policies = policies;
  }

  public CopPort.CopResult check(CopPort.CopRequest request) {
    int timeoutMs = policies.getInt(PolicyService.COP_TIMEOUT_MS);
    Future<CopPort.CopResult> future = executor.submit(() -> port.check(request));
    try {
      return future.get(timeoutMs, TimeUnit.MILLISECONDS);
    } catch (TimeoutException e) {
      future.cancel(true);
      LOG.warn("Confirmation of Payee did not answer within {} ms", timeoutMs);
      throw new DependencyUnavailableException("The payee check did not answer in time");
    } catch (InterruptedException e) {
      future.cancel(true);
      Thread.currentThread().interrupt();
      throw new DependencyUnavailableException("The payee check was interrupted");
    } catch (ExecutionException e) {
      LOG.warn("Confirmation of Payee call failed");
      throw new DependencyUnavailableException("The payee check is unavailable");
    }
  }

  @PreDestroy
  void shutdown() {
    executor.shutdownNow();
  }
}
