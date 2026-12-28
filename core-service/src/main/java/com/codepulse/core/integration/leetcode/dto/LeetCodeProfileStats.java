package com.codepulse.core.integration.leetcode.dto;

import java.time.Instant;
import java.util.Map;

public record LeetCodeProfileStats(
        String username,
        Integer totalSolved,
        Integer easySolved,
        Integer mediumSolved,
        Integer hardSolved,
        Integer activeDays,
        Map<String, Integer> activityCalendar,
        Map<String, Integer> topicStats,
        Instant fetchedAt,
        String dataAvailability,
        boolean stale
) {
}
