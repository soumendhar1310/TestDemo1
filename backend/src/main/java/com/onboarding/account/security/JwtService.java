package com.onboarding.account.security;

import com.onboarding.account.config.AppProperties;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.util.Date;
import java.util.Optional;
import java.util.UUID;
import javax.crypto.SecretKey;
import org.springframework.stereotype.Component;

/** Signs and parses HS256 tokens. Every token carries {@code exp}. */
@Component
public class JwtService {

  public record TokenClaims(UUID userId, UUID sessionId, Instant expiresAt) {}

  private final SecretKey key;
  private final String issuer;
  private final Clock clock;

  public JwtService(AppProperties properties, Clock clock) {
    this.key = Keys.hmacShaKeyFor(properties.jwt().secretKey().getBytes(StandardCharsets.UTF_8));
    this.issuer = properties.jwt().issuer();
    this.clock = clock;
  }

  public String issue(UUID userId, UUID sessionId, Instant issuedAt, Instant expiresAt) {
    return Jwts.builder()
        .issuer(issuer)
        .subject(userId.toString())
        .id(sessionId.toString())
        .issuedAt(Date.from(issuedAt))
        .expiration(Date.from(expiresAt))
        .signWith(key, Jwts.SIG.HS256)
        .compact();
  }

  /** Empty for a malformed, tampered, expired or expiry-less token. */
  public Optional<TokenClaims> parse(String token) {
    try {
      Claims claims = Jwts.parser()
          .verifyWith(key)
          .requireIssuer(issuer)
          .clock(() -> Date.from(clock.instant()))
          .build()
          .parseSignedClaims(token)
          .getPayload();
      if (claims.getExpiration() == null || claims.getSubject() == null || claims.getId() == null) {
        return Optional.empty();
      }
      return Optional.of(new TokenClaims(UUID.fromString(claims.getSubject()), UUID.fromString(claims.getId()),
          claims.getExpiration().toInstant()));
    } catch (JwtException | IllegalArgumentException e) {
      return Optional.empty();
    }
  }
}
