package com.onboarding.account.repository;

import com.onboarding.account.model.CustomerNotification;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CustomerNotificationRepository extends JpaRepository<CustomerNotification, Long> {
  List<CustomerNotification> findByApplicationId(UUID applicationId);
}
