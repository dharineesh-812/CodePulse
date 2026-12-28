package com.codepulse.core.integration.leetcode.mapper;

import com.codepulse.core.integration.common.ContentAvailability;
import com.codepulse.core.integration.common.ExternalApiException;
import com.codepulse.core.integration.common.NormalizedDailyQuestion;
import com.codepulse.core.integration.common.PlatformUrlValidator;
import com.codepulse.core.integration.common.QuestionDifficulty;
import com.codepulse.core.integration.common.QuestionPlatform;
import com.codepulse.core.integration.leetcode.dto.LeetCodeProfileStats;
import com.codepulse.core.integration.leetcode.dto.LeetCodeSubmissionDto;
import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

@Component
public class LeetCodeMapper {

    public NormalizedDailyQuestion mapDailyChallenge(JsonNode root) {
        JsonNode active = root.path("data").path("activeDailyCodingChallengeQuestion");
        if (active.isMissingNode() || active.isNull() || !active.isObject()) {
            throw new ExternalApiException("INVALID_RESPONSE", "Missing activeDailyCodingChallengeQuestion node", false, null);
        }

        String rawDate = textOrNull(active, "date");
        LocalDate questionDate = parseDate(rawDate);

        JsonNode q = active.path("question");
        if (q.isMissingNode() || q.isNull() || !q.isObject()) {
            throw new ExternalApiException("INVALID_RESPONSE", "Missing daily challenge question metadata", false, null);
        }

        String title = textOrNull(q, "title");
        String slug = textOrNull(q, "titleSlug");
        if (title == null || slug == null) {
            throw new ExternalApiException("INVALID_RESPONSE", "Daily challenge title or slug is missing", false, null);
        }

        String externalId = textOrNull(q, "questionFrontendId");
        String originalDifficulty = textOrNull(q, "difficulty");
        QuestionDifficulty difficulty = QuestionDifficulty.normalize(originalDifficulty);

        String rawLink = textOrNull(active, "link");
        if (rawLink == null) {
            rawLink = "/problems/" + slug + "/";
        }
        String validatedUrl = PlatformUrlValidator.validateAndNormalize(QuestionPlatform.LEETCODE, rawLink);

        List<String> tags = new ArrayList<>();
        JsonNode topicTags = q.path("topicTags");
        if (topicTags.isArray()) {
            for (JsonNode tag : topicTags) {
                String name = textOrNull(tag, "name");
                if (name != null) {
                    tags.add(name);
                }
            }
        }

        // Default to METADATA_ONLY for copyright & ToS compliance (no full copyrighted problem statement redistribution).
        return new NormalizedDailyQuestion(
                QuestionPlatform.LEETCODE,
                externalId,
                title,
                slug,
                difficulty,
                originalDifficulty,
                null,
                null,
                null,
                null,
                null,
                validatedUrl,
                questionDate,
                "UTC",
                ContentAvailability.METADATA_ONLY,
                Collections.unmodifiableList(tags)
        );
    }

    public LeetCodeProfileStats mapProfileStats(String requestedUsername, JsonNode root, Instant fetchedAt) {
        JsonNode matched = root.path("data").path("matchedUser");
        if (matched.isMissingNode() || matched.isNull()) {
            return null;
        }
        String username = textOrNull(matched, "username");
        if (username == null) {
            username = requestedUsername;
        }

        Integer total = null;
        Integer easy = null;
        Integer medium = null;
        Integer hard = null;
        JsonNode counts = matched.path("submitStatsGlobal").path("acSubmissionNum");
        if (counts.isArray()) {
            for (JsonNode item : counts) {
                String diff = textOrNull(item, "difficulty");
                if (diff == null || !item.has("count") || !item.get("count").canConvertToInt()) {
                    continue;
                }
                int count = item.get("count").asInt();
                if (count < 0) {
                    continue;
                }
                switch (diff.toUpperCase()) {
                    case "ALL" -> total = count;
                    case "EASY" -> easy = count;
                    case "MEDIUM" -> medium = count;
                    case "HARD" -> hard = count;
                    default -> { }
                }
            }
        }

        boolean hasCounts = total != null || easy != null || medium != null || hard != null;
        String availability = hasCounts ? "PUBLIC_STATS_AVAILABLE" : "METADATA_ONLY";

        // Do not fabricate unavailable calendar or topic stats.
        return new LeetCodeProfileStats(
                username,
                total,
                easy,
                medium,
                hard,
                null,
                Map.of(),
                Map.of(),
                fetchedAt,
                availability,
                false
        );
    }

    public List<LeetCodeSubmissionDto> mapRecentSubmissions(JsonNode root) {
        JsonNode list = root.path("data").path("recentAcSubmissionList");
        if (!list.isArray()) {
            return List.of();
        }
        List<LeetCodeSubmissionDto> submissions = new ArrayList<>();
        for (JsonNode node : list) {
            String id = textOrNull(node, "id");
            String slug = textOrNull(node, "titleSlug");
            String title = textOrNull(node, "title");
            String rawTs = textOrNull(node, "timestamp");
            if (id == null || slug == null || rawTs == null) {
                continue;
            }
            Instant submittedAt;
            try {
                submittedAt = Instant.ofEpochSecond(Long.parseLong(rawTs));
            } catch (NumberFormatException ex) {
                continue;
            }
            submissions.add(new LeetCodeSubmissionDto(id, slug, title, submittedAt, "Accepted", null));
        }
        return Collections.unmodifiableList(submissions);
    }

    private LocalDate parseDate(String rawDate) {
        if (rawDate == null) {
            throw new ExternalApiException("INVALID_RESPONSE", "Daily challenge date is missing", false, null);
        }
        try {
            return LocalDate.parse(rawDate);
        } catch (DateTimeParseException ex) {
            throw new ExternalApiException("INVALID_RESPONSE", "Daily challenge date is invalid", false, null, ex);
        }
    }

    private String textOrNull(JsonNode parent, String field) {
        JsonNode node = parent.get(field);
        if (node == null || node.isNull()) {
            return null;
        }
        String value = node.asText().trim();
        return value.isEmpty() ? null : value;
    }
}
