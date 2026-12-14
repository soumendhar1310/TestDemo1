package com.onboarding.account.dto.application;

import com.onboarding.account.model.SupportNeedCategory;
import java.util.List;
import java.util.UUID;

public record EligibilityRequirementsResponse(UUID productId, String rulesetVersionLabel,
    List<EligibilityQuestion> questions, List<DeclarationRequirement> declarations,
    List<String> sourceOfFundsCategories, List<SupportNeedCategory> supportNeedCategories) {}
