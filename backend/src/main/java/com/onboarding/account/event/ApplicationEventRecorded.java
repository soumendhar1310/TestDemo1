package com.onboarding.account.event;

import java.util.UUID;

/** Published after commit once an ApplicationEvent row is durable. */
public record ApplicationEventRecorded(Long eventId, UUID applicationId, String eventName) {}
