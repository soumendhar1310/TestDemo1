package com.onboarding.account.adapter;

import com.onboarding.account.dto.event.ApplicationEventResponse;
import java.util.List;
import java.util.concurrent.ConcurrentLinkedDeque;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/** Non-production stand-in: keeps the last events in memory and logs ids only (no personal data). */
@Component
@ConditionalOnProperty(name = "app.adapters.mode", havingValue = "sandbox", matchIfMissing = true)
public class SandboxEventStreamingAdapter implements EventStreamingPort {

  private static final Logger LOG = LoggerFactory.getLogger(SandboxEventStreamingAdapter.class);
  private static final int KEEP = 1000;

  private final ConcurrentLinkedDeque<ApplicationEventResponse> published = new ConcurrentLinkedDeque<>();

  @Override
  public void publish(ApplicationEventResponse event) {
    published.addLast(event);
    while (published.size() > KEEP) {
      published.pollFirst();
    }
    LOG.info("Sandbox event stream accepted event {} ({})", event.id(), event.eventName());
  }

  public List<ApplicationEventResponse> published() {
    return List.copyOf(published);
  }
}
