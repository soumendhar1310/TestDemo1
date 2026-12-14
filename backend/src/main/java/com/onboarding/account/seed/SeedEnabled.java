package com.onboarding.account.seed;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;

/** Seeders run only when {@code app.seed.enabled=true} and the run mode is development, local or test. */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@Documented
@ConditionalOnExpression("${app.seed.enabled:false} and '${app.run-mode:development}' matches 'development|local|test'")
public @interface SeedEnabled {}
