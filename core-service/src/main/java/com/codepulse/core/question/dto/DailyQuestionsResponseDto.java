package com.codepulse.core.question.dto;

public record DailyQuestionsResponseDto(
        DailyQuestionDto leetcode,
        DailyQuestionDto geeksforgeeks
) {
}
