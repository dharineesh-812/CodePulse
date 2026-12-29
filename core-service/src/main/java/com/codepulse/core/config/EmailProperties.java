package com.codepulse.core.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

@ConfigurationProperties(prefix = "codepulse.core.email")
public record EmailProperties(
        boolean dailyEmailEnabled,
        boolean schedulerEnabled,
        String fromEmail,
        String fromName,
        String timezone,
        String leetcodeFetchCron,
        String gfgFetchCron,
        String leetcodeEmailCron,
        String gfgEmailCron,
        String retryCron,
        int maxAttempts,
        Duration retryBackoff,
        int workerPoolSize
) {
    public String effectiveFromEmail() {
        return fromEmail == null || fromEmail.isBlank() ? "no-reply@codepulse.local" : fromEmail;
    }

    public String effectiveFromName() {
        return fromName == null || fromName.isBlank() ? "CodePulse" : fromName;
    }

    public String effectiveTimezone() {
        return timezone == null || timezone.isBlank() ? "Asia/Kolkata" : timezone;
    }

    public int effectiveMaxAttempts() {
        return maxAttempts <= 0 ? 3 : maxAttempts;
    }

    public Duration effectiveRetryBackoff() {
        return retryBackoff == null ? Duration.ofMinutes(10) : retryBackoff;
    }

    public int effectiveWorkerPoolSize() {
        return workerPoolSize <= 0 ? 2 : Math.min(8, workerPoolSize);
    }
}
