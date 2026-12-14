package com.onboarding.account.config;

import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.Locale;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.validation.annotation.Validated;

/** Typed, validated application settings (prefix {@code app}). Validated at startup. */
@Validated
@ConfigurationProperties(prefix = "app")
public record AppProperties(
    @NotBlank @DefaultValue("development") String runMode,
    @DefaultValue("true") boolean docsEnabled,
    @Valid @NotNull Jwt jwt,
    @Valid @NotNull Seed seed,
    @Valid @NotNull Adapters adapters,
    @Valid @NotNull WorkItems workItems) {

  public static final String DEV_JWT_SECRET_MARKER = "dev-only-";

  public record Jwt(
      @NotBlank @Size(min = 32, message = "JWT_SECRET_KEY must be at least 32 characters") String secretKey,
      @Min(1) @DefaultValue("480") long ttlMinutes,
      @NotBlank @DefaultValue("onboarding-backend") String issuer) {}

  public record Seed(
      @DefaultValue("false") boolean enabled,
      String email,
      String password,
      String analystEmail,
      String analystPassword) {}

  public record Adapters(@NotBlank @DefaultValue("sandbox") String mode) {}

  public record WorkItems(
      @Min(100) @DefaultValue("2000") long pollIntervalMs,
      @Min(1) @DefaultValue("4") int workers,
      @Min(1) @DefaultValue("100") int queueCapacity,
      @Min(1) @DefaultValue("300") long claimTimeoutSeconds) {}

  /** True for run modes that are not deployed (seed, sandbox adapters and API docs allowed). */
  public boolean isNonDeployed() {
    String mode = runMode.toLowerCase(Locale.ROOT);
    return mode.equals("development") || mode.equals("local") || mode.equals("test");
  }

  @AssertTrue(message = "A development JWT secret must not be used outside development, local or test run modes")
  public boolean isJwtSecretAcceptable() {
    return isNonDeployed() || !jwt.secretKey().startsWith(DEV_JWT_SECRET_MARKER);
  }

  @AssertTrue(message = "Seed credentials are required when app.seed.enabled=true")
  public boolean isSeedConfigurationComplete() {
    if (!seed.enabled()) {
      return true;
    }
    return notBlank(seed.email()) && notBlank(seed.password()) && notBlank(seed.analystEmail())
        && notBlank(seed.analystPassword());
  }

  private static boolean notBlank(String value) {
    return value != null && !value.isBlank();
  }
}
