package com.codepulse.auth.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;
import java.util.List;

@ConfigurationProperties(prefix = "codepulse.auth")
public record AuthProperties(
        boolean mailEnabled,
        String mailFrom,
        String frontendUrl,
        List<String> corsAllowedOrigins,
        boolean requireVerifiedEmailForLogin,
        boolean csrfProtectionEnabled,
        String internalServiceKey,
        CookieProperties cookie,
        JwtProperties jwt,
        VerificationProperties verification,
        RateLimitProperties rateLimit,
        DevSeedProperties devSeed
) {
    public record CookieProperties(
            String refreshName,
            String csrfName,
            boolean secure,
            String sameSite,
            String path
    ) {
    }

    public record JwtProperties(
            String issuer,
            String audience,
            Duration accessTokenExpiration,
            Duration refreshTokenExpiration,
            String privateKeyPath,
            String publicKeyPath,
            boolean generateEphemeralIfMissing
    ) {
    }

    public record VerificationProperties(
            Duration tokenExpiration,
            Duration passwordResetExpiration
    ) {
    }

    public record RateLimitProperties(
            int maxRequests,
            Duration window
    ) {
    }

    public record DevSeedProperties(
            boolean enabled,
            String studentEmail,
            String studentPassword,
            String mentorEmail,
            String mentorPassword
    ) {
    }
}
