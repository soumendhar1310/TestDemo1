package com.onboarding.account.repository;

import com.onboarding.account.model.AgentRun;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AgentRunRepository extends JpaRepository<AgentRun, UUID> {
  List<AgentRun> findByApplicationIdOrderByStartedAtDesc(UUID applicationId);
}
