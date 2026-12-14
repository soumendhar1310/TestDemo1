package com.onboarding.account.config;

import com.onboarding.account.security.CurrentUserArgumentResolver;
import java.util.List;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.AnnotatedElementUtils;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.servlet.config.annotation.PathMatchConfigurer;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/** Applies the API prefix {@code /api/v1} to every application {@code @RestController} in one place. */
@Configuration
public class WebConfig implements WebMvcConfigurer {

  public static final String API_PREFIX = "/api/v1";
  private static final String BASE_PACKAGE = "com.onboarding.account";

  private final CurrentUserArgumentResolver currentUserResolver;

  public WebConfig(CurrentUserArgumentResolver currentUserResolver) {
    this.currentUserResolver = currentUserResolver;
  }

  @Override
  public void configurePathMatch(PathMatchConfigurer configurer) {
    configurer.addPathPrefix(API_PREFIX, type -> type.getPackageName().startsWith(BASE_PACKAGE)
        && AnnotatedElementUtils.hasAnnotation(type, RestController.class));
  }

  @Override
  public void addArgumentResolvers(List<HandlerMethodArgumentResolver> resolvers) {
    resolvers.add(currentUserResolver);
  }
}
