package com.onboarding.account.repository;

import com.onboarding.account.model.ApplicationEvent;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ApplicationEventRepository extends JpaRepository<ApplicationEvent, Long> {
  List<ApplicationEvent> findByApplicationIdOrderByIdAsc(UUID applicationId);
}
