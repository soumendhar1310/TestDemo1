package com.onboarding.account.service;

import com.onboarding.account.model.AgentType;
import java.util.UUID;

/** A text-only advisory seam. It reads, it never writes, and it has no way to change a decision or a state. */
public interface AdvisoryAgent {

  record Context(UUID applicationId, UUID caseId, String question) {}

  record Output(String text, String citedSource, String inputReference) {}

  AgentType type();

  Output run(Context context);
}
