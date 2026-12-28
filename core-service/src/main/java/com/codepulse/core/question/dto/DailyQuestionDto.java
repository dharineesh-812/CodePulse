package com.codepulse.core.question.dto;

import com.codepulse.core.integration.common.ContentAvailability;
import com.codepulse.core.integration.common.QuestionDifficulty;
import com.codepulse.core.integration.common.QuestionPlatform;
import com.codepulse.core.question.entity.DailyQuestion;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public record DailyQuestionDto(
        UUID id,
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
        Instant fetchedAt,
        boolean stale,
        String errorMessage
) {
    public static DailyQuestionDto from(DailyQuestion entity, boolean stale) {
        return new DailyQuestionDto(
                entity.getId(),
                entity.getPlatform(),
                entity.getExternalProblemId(),
                entity.getTitle(),
                entity.getSlug(),
                entity.getDifficulty(),
                entity.getOriginalDifficulty(),
                entity.getProblemHtml(),
                entity.getExamples(),
                entity.getConstraints(),
                entity.getExpectedTimeComplexity(),
                entity.getExpectedAuxiliarySpaceComplexity(),
                entity.getProblemUrl(),
                entity.getQuestionDate(),
                entity.getSourceTimezone(),
                entity.getContentAvailability(),
                entity.getFetchedAt(),
                stale,
                null
        );
    }

    public static DailyQuestionDto unavailable(QuestionPlatform platform, String errorMessage) {
        return new DailyQuestionDto(
                null,
                platform,
                null,
                null,
                null,
                QuestionDifficulty.UNKNOWN,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                platform == QuestionPlatform.GEEKSFORGEEKS ? "Asia/Kolkata" : "UTC",
                ContentAvailability.UNAVAILABLE,
                null,
                false,
                errorMessage
        );
    }
}
