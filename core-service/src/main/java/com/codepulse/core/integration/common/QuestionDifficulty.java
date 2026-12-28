package com.codepulse.core.integration.common;

import java.util.Locale;

public enum QuestionDifficulty {
    EASY,
    MEDIUM,
    HARD,
    UNKNOWN;

    public static QuestionDifficulty normalize(String raw) {
        if (raw == null || raw.isBlank()) {
            return UNKNOWN;
        }
        return switch (raw.trim().toUpperCase(Locale.ROOT)) {
            case "EASY" -> EASY;
            case "MEDIUM" -> MEDIUM;
            case "HARD" -> HARD;
            default -> UNKNOWN;
        };
    }
}
