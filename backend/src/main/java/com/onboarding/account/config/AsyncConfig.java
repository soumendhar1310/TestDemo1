package com.onboarding.account.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/** Enables the scheduled work item poll. The bounded executor itself lives in {@code WorkItemRunner}. */
@Configuration
@EnableScheduling
public class AsyncConfig {}
