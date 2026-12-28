package com.codepulse.core.integration.leetcode.dto;

import java.time.Instant;

public record LeetCodeSubmissionDto(
        String externalSubmissionId,
        String problemSlug,
        String problemTitle,
        Instant submittedAt,
        String status,
        String difficulty
) {
}
