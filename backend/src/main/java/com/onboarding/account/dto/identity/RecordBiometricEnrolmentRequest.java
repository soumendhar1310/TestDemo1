package com.onboarding.account.dto.identity;

import com.onboarding.account.model.EnrolmentStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** A status and a pointer to the external secure store. A biometric template is never accepted. */
public record RecordBiometricEnrolmentRequest(
    @NotNull EnrolmentStatus enrolmentStatus, @Size(max = 200) String secureStoreReference) {}
