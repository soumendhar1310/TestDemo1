package com.onboarding.account.repository;

import com.onboarding.account.model.AnalystRoleAssignment;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AnalystRoleAssignmentRepository extends JpaRepository<AnalystRoleAssignment, UUID> {

  @Query("select a from AnalystRoleAssignment a where a.analystId = :analystId and a.effectiveFrom <= :now "
      + "and (a.effectiveTo is null or a.effectiveTo > :now)")
  List<AnalystRoleAssignment> findActive(@Param("analystId") UUID analystId, @Param("now") Instant now);

  boolean existsByAnalystIdAndRoleName(UUID analystId, String roleName);
}
