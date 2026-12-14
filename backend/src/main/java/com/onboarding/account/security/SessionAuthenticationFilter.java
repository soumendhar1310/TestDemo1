package com.onboarding.account.security;

import com.onboarding.account.service.SessionService;
import com.onboarding.account.util.TokenHasher;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import java.util.Optional;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

/** Verifies the JWT signature, then the session row (hash, expiry, revoked, activity). */
public class SessionAuthenticationFilter extends OncePerRequestFilter {

  private static final String BEARER_PREFIX = "Bearer ";

  private final JwtService jwtService;
  private final SessionService sessionService;

  public SessionAuthenticationFilter(JwtService jwtService, SessionService sessionService) {
    this.jwtService = jwtService;
    this.sessionService = sessionService;
  }

  @Override
  protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
      throws ServletException, IOException {
    String header = request.getHeader(HttpHeaders.AUTHORIZATION);
    if (header != null && header.startsWith(BEARER_PREFIX)) {
      String token = header.substring(BEARER_PREFIX.length()).trim();
      Optional<JwtService.TokenClaims> claims = jwtService.parse(token);
      if (claims.isPresent()) {
        Optional<CurrentUser> user = sessionService.authenticate(TokenHasher.sha256Hex(token),
            claims.get().userId(), claims.get().sessionId());
        user.ifPresent(u -> {
          List<SimpleGrantedAuthority> authorities =
              u.roles().stream().map(r -> new SimpleGrantedAuthority("ROLE_" + r)).toList();
          SecurityContextHolder.getContext()
              .setAuthentication(new UsernamePasswordAuthenticationToken(u, null, authorities));
        });
      }
    }
    chain.doFilter(request, response);
  }
}
