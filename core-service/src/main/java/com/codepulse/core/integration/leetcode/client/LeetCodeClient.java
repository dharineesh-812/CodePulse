package com.codepulse.core.integration.leetcode.client;

import com.codepulse.core.integration.common.ExternalApiException;
import com.codepulse.core.integration.common.ExternalCallExecutor;
import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.Map;

@Component
public class LeetCodeClient {

    private static final String DAILY_CHALLENGE_QUERY = """
            query activeDailyCodingChallengeQuestion {
              activeDailyCodingChallengeQuestion {
                date
                link
                question {
                  questionFrontendId
                  title
                  titleSlug
                  difficulty
                  isPaidOnly
                  topicTags { name slug }
                }
              }
            }
            """;

    private static final String PROFILE_QUERY = """
            query userPublicProfile($username: String!) {
              matchedUser(username: $username) {
                username
                submitStatsGlobal {
                  acSubmissionNum { difficulty count }
                }
              }
            }
            """;

    private static final String RECENT_SUBMISSIONS_QUERY = """
            query recentAcSubmissions($username: String!, $limit: Int!) {
              recentAcSubmissionList(username: $username, limit: $limit) {
                id
                title
                titleSlug
                timestamp
              }
            }
            """;

    private final RestClient restClient;
    private final ExternalCallExecutor executor;

    public LeetCodeClient(
            @Qualifier("leetCodeRestClient") RestClient restClient,
            @Qualifier("leetCodeExecutor") ExternalCallExecutor executor
    ) {
        this.restClient = restClient;
        this.executor = executor;
    }

    public JsonNode fetchDailyChallengeRaw() {
        return postGraphQl(Map.of("query", DAILY_CHALLENGE_QUERY));
    }

    public JsonNode fetchPublicProfileRaw(String username) {
        return postGraphQl(Map.of(
                "query", PROFILE_QUERY,
                "variables", Map.of("username", username)
        ));
    }

    public JsonNode fetchRecentAcceptedSubmissionsRaw(String username, int limit) {
        int safeLimit = Math.min(20, Math.max(1, limit));
        return postGraphQl(Map.of(
                "query", RECENT_SUBMISSIONS_QUERY,
                "variables", Map.of("username", username, "limit", safeLimit)
        ));
    }

    private JsonNode postGraphQl(Map<String, Object> payload) {
        return executor.execute(() -> {
            JsonNode response = restClient.post()
                    .contentType(MediaType.APPLICATION_JSON)
                    .header("Referer", "https://leetcode.com")
                    .body(payload)
                    .retrieve()
                    .body(JsonNode.class);
            if (response == null || !response.isObject()) {
                throw new ExternalApiException("INVALID_RESPONSE", "LeetCode returned an empty or malformed response", false, null);
            }
            if (response.has("errors") && response.get("errors").isArray() && !response.get("errors").isEmpty()) {
                throw new ExternalApiException("GRAPHQL_ERROR", "LeetCode query returned errors", false, null);
            }
            return response;
        });
    }
}
