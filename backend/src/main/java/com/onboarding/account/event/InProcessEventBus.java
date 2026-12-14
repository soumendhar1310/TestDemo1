package com.onboarding.account.event;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
public class InProcessEventBus implements EventBus {

  private static final Logger LOG = LoggerFactory.getLogger(InProcessEventBus.class);

  private final List<Consumer<ApplicationEventRecorded>> subscribers = new CopyOnWriteArrayList<>();

  @Override
  public void publish(ApplicationEventRecorded event) {
    for (Consumer<ApplicationEventRecorded> s : subscribers) {
      try {
        s.accept(event);
      } catch (RuntimeException e) {
        LOG.warn("Event subscriber failed: {}", e.getClass().getSimpleName());
      }
    }
  }

  @Override
  public void subscribe(Consumer<ApplicationEventRecorded> subscriber) {
    subscribers.add(subscriber);
  }
}
