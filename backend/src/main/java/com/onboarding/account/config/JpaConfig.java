package com.onboarding.account.config;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.Optional;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.auditing.DateTimeProvider;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;

@Configuration
@EnableJpaAuditing(dateTimeProviderRef = "auditingDateTimeProvider")
@EnableConfigurationProperties(AppProperties.class)
public class JpaConfig {

  /** UTC clock truncated to milliseconds (SQLite stores epoch milliseconds). */
  @Bean
  public Clock clock() {
    return Clock.tick(Clock.system(ZoneOffset.UTC), java.time.Duration.ofMillis(1));
  }

  @Bean
  public DateTimeProvider auditingDateTimeProvider(Clock clock) {
    return () -> Optional.of(Instant.now(clock).truncatedTo(ChronoUnit.MILLIS));
  }
}
