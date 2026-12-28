package com.codepulse.core.integration.common;

import com.codepulse.core.config.IntegrationProperties;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.concurrent.Semaphore;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Supplier;

/**
 * Bounded concurrency, sliding-window rate limiting, retry with exponential backoff + jitter,
 * and Retry-After handling for safe external read calls.
 * Never retries 400/401/403/404 or invalid-schema errors.
 */
public class ExternalCallExecutor {

    private static final Duration MAX_RETRY_AFTER = Duration.ofSeconds(5);

    private final String platformName;
    private final IntegrationProperties.PlatformConfig config;
    private final Clock clock;
    private final Semaphore concurrencyGuard;
    private final Deque<Instant> callTimestamps = new ArrayDeque<>();

    public ExternalCallExecutor(
            String platformName,
            IntegrationProperties.PlatformConfig config,
            Clock clock
    ) {
        this.platformName = platformName;
        this.config = config;
        this.clock = clock;
        this.concurrencyGuard = new Semaphore(config.effectiveMaxConcurrent());
    }

    public <T> T execute(Supplier<T> call) {
        enforceRateLimit();
        if (!concurrencyGuard.tryAcquire()) {
            throw new ExternalApiException(
                    "EXTERNAL_BUSY",
                    platformName + " integration is temporarily busy",
                    true,
                    HttpStatus.SERVICE_UNAVAILABLE.value()
            );
        }
        try {
            return executeWithRetries(call);
        } finally {
            concurrencyGuard.release();
        }
    }

    private <T> T executeWithRetries(Supplier<T> call) {
        int maxRetries = config.effectiveMaxRetries();
        Duration baseBackoff = config.effectiveRetryBackoff();
        int attempt = 0;

        while (true) {
            attempt++;
            try {
                return call.get();
            } catch (HttpClientErrorException ex) {
                int status = ex.getStatusCode().value();
                if (status == HttpStatus.TOO_MANY_REQUESTS.value() && attempt <= maxRetries) {
                    Duration delay = parseRetryAfter(ex.getResponseHeaders(), baseBackoff, attempt);
                    sleep(delay);
                    continue;
                }
                boolean retryable = status == HttpStatus.TOO_MANY_REQUESTS.value();
                String code = status == 429 ? "RATE_LIMITED" : (status == 403 ? "ACCESS_BLOCKED" : "UPSTREAM_CLIENT_ERROR");
                throw new ExternalApiException(code, platformName + " rejected request with HTTP " + status, retryable, status, ex);
            } catch (HttpServerErrorException | ResourceAccessException ex) {
                Integer status = ex instanceof HttpServerErrorException se ? se.getStatusCode().value() : null;
                if (attempt > maxRetries) {
                    throw new ExternalApiException(
                            "UPSTREAM_UNAVAILABLE",
                            platformName + " is temporarily unavailable",
                            true,
                            status,
                            ex
                    );
                }
                sleep(backoffWithJitter(baseBackoff, attempt));
            }
        }
    }

    private void enforceRateLimit() {
        Instant now = Instant.now(clock);
        Instant cutoff = now.minus(Duration.ofMinutes(1));
        synchronized (callTimestamps) {
            while (!callTimestamps.isEmpty() && !callTimestamps.peekFirst().isAfter(cutoff)) {
                callTimestamps.pollFirst();
            }
            if (callTimestamps.size() >= config.effectiveRateLimit()) {
                throw new ExternalApiException(
                        "RATE_LIMITED",
                        platformName + " request rate limit reached",
                        false,
                        HttpStatus.TOO_MANY_REQUESTS.value()
                );
            }
            callTimestamps.addLast(now);
        }
    }

    private Duration parseRetryAfter(HttpHeaders headers, Duration baseBackoff, int attempt) {
        if (headers != null) {
            String value = headers.getFirst(HttpHeaders.RETRY_AFTER);
            if (value != null && !value.isBlank()) {
                try {
                    long seconds = Long.parseLong(value.trim());
                    Duration parsed = Duration.ofSeconds(Math.max(0L, seconds));
                    return parsed.compareTo(MAX_RETRY_AFTER) > 0 ? MAX_RETRY_AFTER : parsed;
                } catch (NumberFormatException ignored) {
                    // Fall back to exponential backoff below
                }
            }
        }
        return backoffWithJitter(baseBackoff, attempt);
    }

    private Duration backoffWithJitter(Duration base, int attempt) {
        long multiplier = 1L << Math.min(4, attempt - 1);
        long baseMillis = Math.max(0L, base.toMillis()) * multiplier;
        long jitter = baseMillis == 0L ? 0L : ThreadLocalRandom.current().nextLong(0L, Math.max(1L, baseMillis / 3));
        long total = Math.min(MAX_RETRY_AFTER.toMillis(), baseMillis + jitter);
        return Duration.ofMillis(total);
    }

    private void sleep(Duration duration) {
        long millis = Math.max(0L, duration.toMillis());
        if (millis == 0L) {
            return;
        }
        try {
            Thread.sleep(millis);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new ExternalApiException("INTERRUPTED", platformName + " request interrupted", false, null, ex);
        }
    }
}
