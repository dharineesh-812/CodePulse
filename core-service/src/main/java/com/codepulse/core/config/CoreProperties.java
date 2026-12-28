package com.codepulse.core.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;
import java.util.List;

@ConfigurationProperties(prefix = "codepulse.core")
public record CoreProperties(
        String frontendUrl,
        List<String> corsAllowedOrigins,
        AuthServiceClientProperties authService,
        JwtProperties jwt
) {
    public record AuthServiceClientProperties(
            String baseUrl,
            String internalServiceKey,
            Duration connectTimeout,
            Duration readTimeout,
            int maxRetries,
            Duration retryBackoff
    ) {
    }

    public record JwtProperties(
            String issuer,
            String audience,
            String publicKeyPath
    ) {
    }
}
