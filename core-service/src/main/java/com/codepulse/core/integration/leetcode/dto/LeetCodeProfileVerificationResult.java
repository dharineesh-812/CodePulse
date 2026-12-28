package com.codepulse.core.integration.leetcode.dto;

import java.time.Instant;

public record LeetCodeProfileVerificationResult(
        String username,
        VerificationStatus status,
        boolean publicProfileExists,
        String message,
        Instant checkedAt
) {
    public enum VerificationStatus {
        FOUND,
        NOT_FOUND,
        UNAVAILABLE
    }
}
