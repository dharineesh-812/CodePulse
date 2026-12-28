package com.codepulse.core.integration.common;

import java.time.LocalDate;
import java.util.List;

public record NormalizedDailyQuestion(
        QuestionPlatform platform,
        String externalProblemId,
        String title,
        String slug,
        QuestionDifficulty difficulty,
        String originalDifficulty,
        String problemHtml,
        String examples,
        String constraints,
        String expectedTimeComplexity,
        String expectedAuxiliarySpaceComplexity,
        String problemUrl,
        LocalDate questionDate,
        String sourceTimezone,
        ContentAvailability contentAvailability,
        List<String> topicTags
) {
}
