package com.onboarding.account.dto.application;

/** Service result of a start: the body plus whether a new application was created (201) or not (200). */
public record StartOutcome(StartApplicationResponse body, boolean created, boolean replayed) {}
