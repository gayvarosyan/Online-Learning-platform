package com.learnhub.enrollmentservice.ai;

import java.util.Optional;

public interface AiTextGenerationService {

    Optional<String> generate(String prompt);
}
