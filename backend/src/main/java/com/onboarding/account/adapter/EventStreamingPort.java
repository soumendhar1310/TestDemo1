package com.onboarding.account.adapter;

import com.onboarding.account.dto.event.ApplicationEventResponse;

/** Seam to the event streaming platform. Receives persisted ApplicationEvent evidence after commit. */
public interface EventStreamingPort {

  /** Throws a runtime exception on failure so the work item is retried. */
  void publish(ApplicationEventResponse event);
}
