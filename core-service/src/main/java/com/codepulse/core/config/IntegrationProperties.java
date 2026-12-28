package com.codepulse.core.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

@ConfigurationProperties(prefix = "codepulse.core.integrations")
public record IntegrationProperties(
        PlatformConfig leetcode,
        PlatformConfig geeksforgeeks
) {
    public record PlatformConfig(
            boolean enabled,
            String baseUrl,
            Duration connectTimeout,
            Duration readTimeout,
            Duration cacheTtl,
            int rateLimitPerMinute,
            int maxRetries,
            Duration retryBackoff,
            int maxConcurrent
    ) {
        public Duration effectiveConnectTimeout() {
            return connectTimeout == null ? Duration.ofSeconds(3) : connectTimeout;
        }

        public Duration effectiveReadTimeout() {
            return readTimeout == null ? Duration.ofSeconds(8) : readTimeout;
        }

        public Duration effectiveCacheTtl() {
            return cacheTtl == null ? Duration.ofMinutes(15) : cacheTtl;
        }

        public int effectiveRateLimit() {
            return rateLimitPerMinute <= 0 ? 10 : rateLimitPerMinute;
        }

        public int effectiveMaxRetries() {
            return Math.max(0, maxRetries);
        }

        public Duration effectiveRetryBackoff() {
            return retryBackoff == null ? Duration.ofMillis(250) : retryBackoff;
        }

        public int effectiveMaxConcurrent() {
            return maxConcurrent <= 0 ? 2 : maxConcurrent;
        }
    }
}
