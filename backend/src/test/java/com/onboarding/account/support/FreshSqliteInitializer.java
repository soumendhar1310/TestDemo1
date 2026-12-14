package com.onboarding.account.support;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.springframework.context.ApplicationContextInitializer;
import org.springframework.context.ConfigurableApplicationContext;

/** Deletes the throwaway test database so Liquibase builds it from nothing. */
public class FreshSqliteInitializer implements ApplicationContextInitializer<ConfigurableApplicationContext> {

  @Override
  public void initialize(ConfigurableApplicationContext context) {
    for (String suffix : new String[] {"", "-wal", "-shm"}) {
      try {
        Files.deleteIfExists(Path.of("target/test-app.db" + suffix));
      } catch (IOException e) {
        throw new IllegalStateException("Cannot reset the test database", e);
      }
    }
  }
}
