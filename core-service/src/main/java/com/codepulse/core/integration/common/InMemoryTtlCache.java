package com.codepulse.core.integration.common;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

/**
 * Lightweight in-process TTL cache with single-flight request deduplication.
 */
public class InMemoryTtlCache<V> {

    private record Entry<V>(V value, Instant expiresAt) {
        boolean isExpired(Instant now) {
            return !expiresAt.isAfter(now);
        }
    }

    private final ConcurrentHashMap<String, Entry<V>> entries = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, CompletableFuture<V>> inFlight = new ConcurrentHashMap<>();
    private final Duration ttl;
    private final Clock clock;

    public InMemoryTtlCache(Duration ttl, Clock clock) {
        this.ttl = ttl == null ? Duration.ofMinutes(15) : ttl;
        this.clock = clock;
    }

    public V getIfFresh(String key) {
        Entry<V> entry = entries.get(key);
        if (entry == null || entry.isExpired(Instant.now(clock))) {
            return null;
        }
        return entry.value();
    }

    public V getOrLoad(String key, Supplier<V> loader) {
        V cached = getIfFresh(key);
        if (cached != null) {
            return cached;
        }

        CompletableFuture<V> created = new CompletableFuture<>();
        CompletableFuture<V> existing = inFlight.putIfAbsent(key, created);
        if (existing != null) {
            try {
                return existing.join();
            } catch (CompletionException ex) {
                throw unwrap(ex);
            }
        }

        try {
            V loaded = loader.get();
            if (loaded != null) {
                entries.put(key, new Entry<>(loaded, Instant.now(clock).plus(ttl)));
            }
            created.complete(loaded);
            return loaded;
        } catch (RuntimeException ex) {
            created.completeExceptionally(ex);
            throw ex;
        } finally {
            inFlight.remove(key, created);
        }
    }

    public void evict(String key) {
        entries.remove(key);
    }

    private RuntimeException unwrap(CompletionException ex) {
        Throwable cause = ex.getCause();
        if (cause instanceof RuntimeException runtime) {
            return runtime;
        }
        return new RuntimeException(cause == null ? ex : cause);
    }
}
