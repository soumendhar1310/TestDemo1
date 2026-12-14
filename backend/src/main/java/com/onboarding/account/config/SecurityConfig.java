package com.onboarding.account.config;

import com.onboarding.account.security.JwtService;
import com.onboarding.account.security.ProblemJsonAuthHandlers;
import com.onboarding.account.security.SessionAuthenticationFilter;
import com.onboarding.account.service.SessionService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.HeadersConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

  public static final int BCRYPT_STRENGTH = 12;

  @Bean
  public PasswordEncoder passwordEncoder() {
    return new BCryptPasswordEncoder(BCRYPT_STRENGTH);
  }

  @Bean
  public SecurityFilterChain securityFilterChain(HttpSecurity http, JwtService jwtService,
      SessionService sessionService, ProblemJsonAuthHandlers handlers, AppProperties properties) throws Exception {
    http
        .csrf(csrf -> csrf.disable())
        .cors(Customizer.withDefaults())
        .formLogin(f -> f.disable())
        .httpBasic(b -> b.disable())
        .logout(l -> l.disable())
        .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
        .headers(h -> h
            .contentTypeOptions(Customizer.withDefaults())
            .frameOptions(HeadersConfigurer.FrameOptionsConfig::deny)
            .httpStrictTransportSecurity(hsts -> hsts.includeSubDomains(true).maxAgeInSeconds(31536000)
                .requestMatcher(request -> true)))
        .exceptionHandling(e -> e.authenticationEntryPoint(handlers).accessDeniedHandler(handlers))
        .authorizeHttpRequests(a -> {
          a.requestMatchers(HttpMethod.POST, WebConfig.API_PREFIX + "/auth/login").permitAll();
          a.requestMatchers(HttpMethod.GET, WebConfig.API_PREFIX + "/products",
              WebConfig.API_PREFIX + "/products/{productId}").permitAll();
          a.requestMatchers(HttpMethod.POST, WebConfig.API_PREFIX + "/applications",
              WebConfig.API_PREFIX + "/applications/resume").permitAll();
          a.requestMatchers("/actuator/health/**", "/actuator/health", "/actuator/info", "/actuator/prometheus")
              .permitAll();
          a.requestMatchers("/error").permitAll();
          if (properties.docsEnabled()) {
            a.requestMatchers("/v3/api-docs", "/v3/api-docs/**", "/swagger-ui.html", "/swagger-ui/**").permitAll();
          }
          a.anyRequest().authenticated();
        })
        .addFilterBefore(new SessionAuthenticationFilter(jwtService, sessionService),
            UsernamePasswordAuthenticationFilter.class);
    return http.build();
  }
}
