package com.codepulse.core.integration;

import com.codepulse.core.config.IntegrationProperties;
import com.codepulse.core.integration.common.ContentAvailability;
import com.codepulse.core.integration.common.ExternalApiException;
import com.codepulse.core.integration.common.ExternalCallExecutor;
import com.codepulse.core.integration.common.HtmlSanitizer;
import com.codepulse.core.integration.common.InMemoryTtlCache;
import com.codepulse.core.integration.common.NormalizedDailyQuestion;
import com.codepulse.core.integration.common.PlatformUrlValidator;
import com.codepulse.core.integration.common.QuestionDifficulty;
import com.codepulse.core.integration.common.QuestionPlatform;
import com.codepulse.core.integration.geeksforgeeks.mapper.GeeksForGeeksMapper;
import com.codepulse.core.integration.leetcode.dto.LeetCodeProfileStats;
import com.codepulse.core.integration.leetcode.mapper.LeetCodeMapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ExternalIntegrationsTest {

    private final ObjectMapper objectMapper = new ObjectMapper();
    private final HtmlSanitizer sanitizer = new HtmlSanitizer();
    private final LeetCodeMapper leetCodeMapper = new LeetCodeMapper();
    private final GeeksForGeeksMapper gfgMapper = new GeeksForGeeksMapper(sanitizer);

    @Test
    void parsesLeetCodeDailyChallengeAndNormalizesMetadataOnly() throws Exception {
        String json = """
                {
                  "data": {
                    "activeDailyCodingChallengeQuestion": {
                      "date": "2026-12-28",
                      "link": "/problems/two-sum/",
                      "question": {
                        "questionFrontendId": "1",
                        "title": "Two Sum",
                        "titleSlug": "two-sum",
                        "difficulty": "Easy",
                        "topicTags": [{ "name": "Array" }, { "name": "Hash Table" }]
                      }
                    }
                  }
                }
                """;
        NormalizedDailyQuestion q = leetCodeMapper.mapDailyChallenge(objectMapper.readTree(json));
        assertEquals(QuestionPlatform.LEETCODE, q.platform());
        assertEquals("1", q.externalProblemId());
        assertEquals("Two Sum", q.title());
        assertEquals("two-sum", q.slug());
        assertEquals(QuestionDifficulty.EASY, q.difficulty());
        assertEquals("https://leetcode.com/problems/two-sum/", q.problemUrl());
        assertEquals(LocalDate.of(2026, 12, 28), q.questionDate());
        assertEquals(ContentAvailability.METADATA_ONLY, q.contentAvailability());
        assertEquals(List.of("Array", "Hash Table"), q.topicTags());
    }

    @Test
    void rejectsInvalidLeetCodeResponsesAndUnsafeUrls() {
        assertThrows(ExternalApiException.class, () -> leetCodeMapper.mapDailyChallenge(objectMapper.createObjectNode()));
        assertThrows(ExternalApiException.class, () ->
                PlatformUrlValidator.validateAndNormalize(QuestionPlatform.LEETCODE, "https://leetcode.com.evil.example/x"));
        assertThrows(ExternalApiException.class, () ->
                PlatformUrlValidator.validateAndNormalize(QuestionPlatform.LEETCODE, "javascript:alert(1)"));
        assertThrows(ExternalApiException.class, () ->
                PlatformUrlValidator.validateAndNormalize(QuestionPlatform.GEEKSFORGEEKS, "http://www.geeksforgeeks.org/x"));
    }

    @Test
    void parsesLeetCodeProfileStatsAndHandlesMissingProfile() throws Exception {
        String found = """
                {
                  "data": {
                    "matchedUser": {
                      "username": "alice_lc",
                      "submitStatsGlobal": {
                        "acSubmissionNum": [
                          { "difficulty": "All", "count": 42 },
                          { "difficulty": "Easy", "count": 20 },
                          { "difficulty": "Medium", "count": 17 },
                          { "difficulty": "Hard", "count": 5 }
                        ]
                      }
                    }
                  }
                }
                """;
        LeetCodeProfileStats stats = leetCodeMapper.mapProfileStats("alice_lc", objectMapper.readTree(found), Instant.now());
        assertEquals(42, stats.totalSolved());
        assertEquals(20, stats.easySolved());
        assertEquals(17, stats.mediumSolved());
        assertEquals(5, stats.hardSolved());
        assertEquals("PUBLIC_STATS_AVAILABLE", stats.dataAvailability());
        assertTrue(stats.activityCalendar().isEmpty());

        String missing = "{\"data\":{\"matchedUser\":null}}";
        assertNull(leetCodeMapper.mapProfileStats("ghost", objectMapper.readTree(missing), Instant.now()));
    }

    @Test
    void parsesGfgHtmlAndSanitizesUnsafeMarkup() {
        String html = """
                <html>
                  <head>
                    <meta property="og:title" content="Kadane's Algorithm | GeeksforGeeks"/>
                    <meta property="og:description" content="Find max subarray sum <script>alert(1)</script>"/>
                    <link rel="canonical" href="https://www.geeksforgeeks.org/problems/kadanes-algorithm/1"/>
                  </head>
                  <body>
                    <script>evil()</script>
                    <p>Difficulty: Medium</p>
                    <p>Expected Time Complexity: O(N)</p>
                    <p>Expected Auxiliary Space: O(1)</p>
                  </body>
                </html>
                """;
        NormalizedDailyQuestion q = gfgMapper.mapPotdHtml(html, LocalDate.of(2026, 12, 28));
        assertEquals(QuestionPlatform.GEEKSFORGEEKS, q.platform());
        assertEquals("Kadane's Algorithm", q.title());
        assertEquals(QuestionDifficulty.MEDIUM, q.difficulty());
        assertEquals("O(N)", q.expectedTimeComplexity());
        assertEquals("O(1)", q.expectedAuxiliarySpaceComplexity());
        assertEquals("https://www.geeksforgeeks.org/problems/kadanes-algorithm/1", q.problemUrl());
        assertFalse(q.problemHtml().contains("<script"));

        String dirty = "<p onclick=\"hack()\">Hello</p><script>alert(1)</script><iframe src=\"https://evil.test\"></iframe><a href=\"javascript:alert(2)\">bad</a><a href=\"https://leetcode.com\">ok</a>";
        String clean = sanitizer.sanitize(dirty);
        assertFalse(clean.contains("onclick"));
        assertFalse(clean.contains("<script"));
        assertFalse(clean.contains("<iframe"));
        assertFalse(clean.contains("javascript:"));
        assertTrue(clean.contains("https://leetcode.com"));
        assertTrue(clean.contains("noopener noreferrer"));
    }

    @Test
    void executorRetries429And500ButNeverRetries403() {
        IntegrationProperties.PlatformConfig cfg = new IntegrationProperties.PlatformConfig(
                true, "https://example.com", Duration.ofSeconds(1), Duration.ofSeconds(1),
                Duration.ofMinutes(5), 20, 2, Duration.ZERO, 2
        );
        ExternalCallExecutor executor = new ExternalCallExecutor("Test", cfg, Clock.systemUTC());

        AtomicInteger attempts500 = new AtomicInteger();
        String ok = executor.execute(() -> {
            if (attempts500.incrementAndGet() < 2) {
                throw new HttpServerErrorException(HttpStatus.INTERNAL_SERVER_ERROR);
            }
            return "recovered";
        });
        assertEquals("recovered", ok);
        assertEquals(2, attempts500.get());

        AtomicInteger attempts429 = new AtomicInteger();
        HttpHeaders headers = new HttpHeaders();
        headers.set(HttpHeaders.RETRY_AFTER, "0");
        String ok429 = executor.execute(() -> {
            if (attempts429.incrementAndGet() < 2) {
                throw HttpClientErrorException.create(HttpStatus.TOO_MANY_REQUESTS, "Too Many", headers, new byte[0], StandardCharsets.UTF_8);
            }
            return "ok429";
        });
        assertEquals("ok429", ok429);
        assertEquals(2, attempts429.get());

        AtomicInteger attempts403 = new AtomicInteger();
        assertThrows(ExternalApiException.class, () -> executor.execute(() -> {
            attempts403.incrementAndGet();
            throw HttpClientErrorException.create(HttpStatus.FORBIDDEN, "Forbidden", HttpHeaders.EMPTY, new byte[0], StandardCharsets.UTF_8);
        }));
        assertEquals(1, attempts403.get());

        AtomicInteger attemptsTimeout = new AtomicInteger();
        assertThrows(ExternalApiException.class, () -> executor.execute(() -> {
            attemptsTimeout.incrementAndGet();
            throw new ResourceAccessException("timed out");
        }));
        assertEquals(3, attemptsTimeout.get());
    }

    @Test
    void cacheDeduplicatesConcurrentInFlightLoads() throws Exception {
        Clock clock = Clock.fixed(Instant.parse("2026-12-28T10:00:00Z"), ZoneOffset.UTC);
        InMemoryTtlCache<String> cache = new InMemoryTtlCache<>(Duration.ofMinutes(5), clock);
        AtomicInteger loads = new AtomicInteger();

        CompletableFuture<String> f1 = CompletableFuture.supplyAsync(() -> cache.getOrLoad("k", () -> {
            loads.incrementAndGet();
            try { Thread.sleep(50); } catch (InterruptedException ignored) {}
            return "value";
        }));
        CompletableFuture<String> f2 = CompletableFuture.supplyAsync(() -> cache.getOrLoad("k", () -> {
            loads.incrementAndGet();
            return "value";
        }));

        assertEquals("value", f1.get());
        assertEquals("value", f2.get());
        assertEquals(1, loads.get());
    }
}
