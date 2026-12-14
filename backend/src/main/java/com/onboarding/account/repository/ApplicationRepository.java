package com.onboarding.account.repository;

import com.onboarding.account.model.Application;
import com.onboarding.account.model.LifecycleState;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ApplicationRepository extends JpaRepository<Application, UUID> {

  Optional<Application> findByApplicantIdAndProductIdAndActiveMarker(UUID applicantId, UUID productId, String marker);

  Optional<Application> findByResumptionTokenHash(String hash);

  Optional<Application> findByApplicationReference(String reference);

  Page<Application> findByApplicantId(UUID applicantId, Pageable pageable);

  Page<Application> findByApplicantIdAndLifecycleState(UUID applicantId, LifecycleState state, Pageable pageable);

  List<Application> findByIdIn(Collection<UUID> ids);

  List<Application> findByApplicantIdAndIdIn(UUID applicantId, Collection<UUID> ids);
}
