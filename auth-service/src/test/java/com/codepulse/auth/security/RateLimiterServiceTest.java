package com.codepulse.auth.security;

import com.codepulse.auth.config.AuthProperties;
import com.codepulse.auth.exception.RateLimitExceededException;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

class RateLimiterServiceTest {

    @Test
    void enforcesMaxRequestsPerWindow() {
        AuthProperties props = new AuthProperties(
                false,
                "no-reply@codepulse.local",
                "http://localhost:5173",
                List.of("http://localhost:5173"),
                false,
                true,
                "test-internal-service-key",
                new AuthProperties.CookieProperties("cp_refresh_token", "XSRF-TOKEN", false, "Lax", "/api/auth"),
                new AuthProperties.JwtProperties("codepulse-auth", "codepulse-api", Duration.ofMinutes(15), Duration.ofDays(7), "", "", true),
                new AuthProperties.VerificationProperties(Duration.ofHours(24), Duration.ofHours(1)),
                new AuthProperties.RateLimitProperties(2, Duration.ofMinutes(15)),
                new AuthProperties.DevSeedProperties(false, "", "", "", "")
        );
        Clock fixedClock = Clock.fixed(Instant.parse("2026-12-25T10:00:00Z"), ZoneOffset.UTC);
        RateLimiterService limiter = new RateLimiterService(props, fixedClock);

        assertDoesNotThrow(() -> limiter.checkAllowed("forgot-password", "127.0.0.1:abc"));
        assertDoesNotThrow(() -> limiter.checkAllowed("forgot-password", "127.0.0.1:abc"));
        assertThrows(RateLimitExceededException.class, () -> limiter.checkAllowed("forgot-password", "127.0.0.1:abc"));
    }
}
