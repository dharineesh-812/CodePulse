package com.codepulse.core.integration.leetcode.service;

import com.codepulse.core.config.IntegrationProperties;
import com.codepulse.core.integration.common.ExternalApiException;
import com.codepulse.core.integration.common.InMemoryTtlCache;
import com.codepulse.core.integration.common.NormalizedDailyQuestion;
import com.codepulse.core.integration.leetcode.client.LeetCodeClient;
import com.codepulse.core.integration.leetcode.dto.LeetCodeProfileStats;
import com.codepulse.core.integration.leetcode.dto.LeetCodeProfileVerificationResult;
import com.codepulse.core.integration.leetcode.dto.LeetCodeSubmissionDto;
import com.codepulse.core.integration.leetcode.mapper.LeetCodeMapper;
import com.fasterxml.jackson.databind.JsonNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Locale;

@Service
public class LeetCodeService {

    private static final Logger log = LoggerFactory.getLogger(LeetCodeService.class);

    private final LeetCodeClient client;
    private final LeetCodeMapper mapper;
    private final IntegrationProperties properties;
    private final Clock clock;
    private final InMemoryTtlCache<NormalizedDailyQuestion> dailyCache;
    private final InMemoryTtlCache<LeetCodeProfileStats> profileCache;

    public LeetCodeService(
            LeetCodeClient client,
            LeetCodeMapper mapper,
            IntegrationProperties properties,
            Clock clock
    ) {
        this.client = client;
        this.mapper = mapper;
        this.properties = properties;
        this.clock = clock;
        this.dailyCache = new InMemoryTtlCache<>(properties.leetcode().effectiveCacheTtl(), clock);
        this.profileCache = new InMemoryTtlCache<>(properties.leetcode().effectiveCacheTtl(), clock);
    }

    public boolean isEnabled() {
        return properties.leetcode().enabled();
    }

    public NormalizedDailyQuestion fetchDailyChallenge() {
        if (!isEnabled()) {
            throw new ExternalApiException("INTEGRATION_DISABLED", "LeetCode integration is disabled", false, null);
        }
        return dailyCache.getOrLoad("daily", () -> mapper.mapDailyChallenge(client.fetchDailyChallengeRaw()));
    }

    public LeetCodeProfileVerificationResult verifyPublicProfile(String username) {
        Instant now = Instant.now(clock);
        if (!isEnabled()) {
            return new LeetCodeProfileVerificationResult(
                    username,
                    LeetCodeProfileVerificationResult.VerificationStatus.UNAVAILABLE,
                    false,
                    "LeetCode integration is currently disabled.",
                    now
            );
        }
        try {
            JsonNode root = client.fetchPublicProfileRaw(username);
            JsonNode matched = root.path("data").path("matchedUser");
            if (matched.isMissingNode() || matched.isNull()) {
                return new LeetCodeProfileVerificationResult(
                        username,
                        LeetCodeProfileVerificationResult.VerificationStatus.NOT_FOUND,
                        false,
                        "No public LeetCode profile was found for this username.",
                        now
                );
            }
            LeetCodeProfileStats stats = mapper.mapProfileStats(username, root, now);
            if (stats != null) {
                profileCache.evict(cacheKey(username));
            }
            return new LeetCodeProfileVerificationResult(
                    username,
                    LeetCodeProfileVerificationResult.VerificationStatus.FOUND,
                    true,
                    "Public LeetCode profile found. Note: profile existence does not prove account ownership.",
                    now
            );
        } catch (ExternalApiException ex) {
            log.warn("LeetCode profile verification unavailable: {}", ex.getCode());
            return new LeetCodeProfileVerificationResult(
                    username,
                    LeetCodeProfileVerificationResult.VerificationStatus.UNAVAILABLE,
                    false,
                    "LeetCode verification is temporarily unavailable. Please retry later.",
                    now
            );
        }
    }

    public LeetCodeProfileStats fetchProfileStats(String username) {
        if (!isEnabled()) {
            throw new ExternalApiException("INTEGRATION_DISABLED", "LeetCode integration is disabled", false, null);
        }
        String key = cacheKey(username);
        LeetCodeProfileStats result = profileCache.getOrLoad(key, () -> {
            JsonNode raw = client.fetchPublicProfileRaw(username);
            LeetCodeProfileStats mapped = mapper.mapProfileStats(username, raw, Instant.now(clock));
            if (mapped == null) {
                throw new ExternalApiException("PROFILE_NOT_FOUND", "Public LeetCode profile not found", false, 404);
            }
            return mapped;
        });
        return result;
    }

    public List<LeetCodeSubmissionDto> fetchRecentAcceptedSubmissions(String username, int limit) {
        if (!isEnabled()) {
            throw new ExternalApiException("INTEGRATION_DISABLED", "LeetCode integration is disabled", false, null);
        }
        JsonNode raw = client.fetchRecentAcceptedSubmissionsRaw(username, limit);
        return mapper.mapRecentSubmissions(raw);
    }

    private String cacheKey(String username) {
        return "profile:" + username.trim().toLowerCase(Locale.ROOT);
    }
}
