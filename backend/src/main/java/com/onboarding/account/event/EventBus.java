package com.onboarding.account.event;

import java.util.function.Consumer;

public interface EventBus {

  void publish(ApplicationEventRecorded event);

  void subscribe(Consumer<ApplicationEventRecorded> subscriber);
}
