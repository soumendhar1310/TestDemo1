package com.onboarding.account.dto.identity;

import com.onboarding.account.model.DocumentType;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

/** Type, expiry and a reference to the protected capture. Document content is never accepted. */
public record SubmitFallbackDocumentRequest(
    @NotNull DocumentType documentType, @NotNull LocalDate expiryDate, @Size(max = 200) String captureReference) {}
