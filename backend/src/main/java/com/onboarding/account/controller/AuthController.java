package com.onboarding.account.controller;

import com.onboarding.account.dto.auth.LoginRequest;
import com.onboarding.account.dto.auth.LoginResponse;
import com.onboarding.account.dto.auth.PrincipalResponse;
import com.onboarding.account.security.ClientAddressResolver;
import com.onboarding.account.security.CurrentUser;
import com.onboarding.account.service.AuthService;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Mounted under {@code /api/v1} by {@code WebConfig}; declares only its resource path. */
@RestController
@RequestMapping("/auth")
public class AuthController {

  private final AuthService auth;

  public AuthController(AuthService auth) {
    this.auth = auth;
  }

  @PostMapping("/login")
  @SecurityRequirements
  public LoginResponse login(@Valid @RequestBody LoginRequest request, HttpServletRequest http) {
    return auth.login(request.loginName(), request.password(), ClientAddressResolver.resolve(http));
  }

  @PostMapping("/logout")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void logout(@Parameter(hidden = true) CurrentUser user) {
    auth.logout(user);
  }

  @GetMapping("/me")
  public PrincipalResponse me(@Parameter(hidden = true) CurrentUser user) {
    return auth.me(user);
  }
}
