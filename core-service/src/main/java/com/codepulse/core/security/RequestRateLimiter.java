package com.codepulse.core.security;

import com.codepulse.core.mentorship.exception.MentorshipException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class RequestRateLimiter {

    private static final int DEFAULT_MAX_REQUESTS = 10;
    private static final Duration DEFAULT_WINDOW = Duration.ofMinutes(15);

    private final ConcurrentHashMap<String, Deque<Instant>> buckets = new ConcurrentHashMap<>();
    private final Clock clock;

    public RequestRateLimiter(Clock clock) {
        this.clock = clock;
    }

    public void checkAllowed(String bucket, String key) {
        checkAllowed(bucket, key, DEFAULT_MAX_REQUESTS, DEFAULT_WINDOW);
    }

    public void checkAllowed(String bucket, String key, int maxRequests, Duration window) {
        String compositeKey = bucket + ":" + (key == null ? "unknown" : key);
        Instant now = Instant.now(clock);
        Instant cutoff = now.minus(window);
        Deque<Instant> timestamps = buckets.computeIfAbsent(compositeKey, k -> new ArrayDeque<>());
        synchronized (timestamps) {
            while (!timestamps.isEmpty() && !timestamps.peekFirst().isAfter(cutoff)) {
                timestamps.pollFirst();
            }
            if (timestamps.size() >= maxRequests) {
                throw new MentorshipException(
                        HttpStatus.TOO_MANY_REQUESTS,
                        "RATE_LIMITED",
                        "Too many mentorship requests. Please try again later."
                );
            }
            timestamps.addLast(now);
        }
    }
}
