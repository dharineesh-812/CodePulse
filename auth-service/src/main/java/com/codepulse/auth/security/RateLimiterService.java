package com.codepulse.auth.security;

import com.codepulse.auth.config.AuthProperties;
import com.codepulse.auth.exception.RateLimitExceededException;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class RateLimiterService {

    private final ConcurrentHashMap<String, Deque<Instant>> buckets = new ConcurrentHashMap<>();
    private final AuthProperties authProperties;
    private final Clock clock;

    public RateLimiterService(AuthProperties authProperties, Clock clock) {
        this.authProperties = authProperties;
        this.clock = clock;
    }

    public void checkAllowed(String bucket, String key) {
        String compositeKey = bucket + ":" + (key == null ? "unknown" : key);
        int maxRequests = Math.max(1, authProperties.rateLimit().maxRequests());
        Duration window = authProperties.rateLimit().window();
        Instant now = Instant.now(clock);
        Instant cutoff = now.minus(window);

        Deque<Instant> timestamps = buckets.computeIfAbsent(compositeKey, k -> new ArrayDeque<>());
        synchronized (timestamps) {
            while (!timestamps.isEmpty() && !timestamps.peekFirst().isAfter(cutoff)) {
                timestamps.pollFirst();
            }
            if (timestamps.size() >= maxRequests) {
                throw new RateLimitExceededException("Too many requests. Please try again later.");
            }
            timestamps.addLast(now);
        }
    }
}
