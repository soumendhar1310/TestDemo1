package com.onboarding.account.dto.application;

import java.util.List;

public record EligibilityQuestion(String questionCode, String prompt, String answerType, List<String> choices,
    boolean required) {}
