package com.onboarding.account.repository;

import com.onboarding.account.model.AuthSession;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AuthSessionRepository extends JpaRepository<AuthSession, UUID> {

  Optional<AuthSession> findByTokenHash(String tokenHash);

  @Modifying
  @Query("update AuthSession s set s.lastActivityAt = :at where s.id = :id")
  int touch(@Param("id") UUID id, @Param("at") Instant at);

  @Modifying
  @Query("update AuthSession s set s.revokedAt = :at where s.userId = :userId and s.revokedAt is null")
  int revokeAllForUser(@Param("userId") UUID userId, @Param("at") Instant at);
}
