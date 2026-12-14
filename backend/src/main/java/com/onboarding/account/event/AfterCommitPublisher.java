package com.onboarding.account.event;

import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/** Hands events to the bus only once the surrounding transaction has committed (never on rollback). */
@Component
public class AfterCommitPublisher {

  private final EventBus bus;

  public AfterCommitPublisher(EventBus bus) {
    this.bus = bus;
  }

  public void publish(ApplicationEventRecorded event) {
    if (!TransactionSynchronizationManager.isSynchronizationActive()) {
      bus.publish(event);
      return;
    }
    TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
      @Override
      public void afterCommit() {
        bus.publish(event);
      }
    });
  }
}
