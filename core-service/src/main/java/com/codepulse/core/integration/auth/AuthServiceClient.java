package com.codepulse.core.integration.auth;

import com.codepulse.core.config.CoreProperties;
import com.codepulse.core.exception.UpstreamServiceException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;

import java.time.Duration;
import java.util.Map;
import java.util.Optional;

/**
 * Internal REST client for auth-service identity lookups.
 * Uses X-Internal-Service-Key (never logged) with bounded retries for safe GET calls only.
 */
@Component
public class AuthServiceClient {

    public static final String SERVICE_KEY_HEADER = "X-Internal-Service-Key";
    private static final Logger log = LoggerFactory.getLogger(AuthServiceClient.class);

    private final RestClient authRestClient;
    private final CoreProperties properties;

    public AuthServiceClient(RestClient authRestClient, CoreProperties properties) {
        this.authRestClient = authRestClient;
        this.properties = properties;
    }

    public Optional<AuthUserIdentity> getUserById(String userId) {
        String serviceKey = requireServiceKey();
        int maxRetries = Math.max(0, properties.authService().maxRetries());
        Duration backoff = properties.authService().retryBackoff() == null
                ? Duration.ofMillis(200)
                : properties.authService().retryBackoff();

        int attempt = 0;
        while (true) {
            attempt++;
            try {
                AuthUserIdentity identity = authRestClient.get()
                        .uri("/internal/users/{userId}", userId)
                        .header(SERVICE_KEY_HEADER, serviceKey)
                        .accept(MediaType.APPLICATION_JSON)
                        .retrieve()
                        .body(AuthUserIdentity.class);
                return Optional.ofNullable(identity);
            } catch (HttpClientErrorException ex) {
                if (ex.getStatusCode() == HttpStatus.NOT_FOUND) {
                    return Optional.empty();
                }
                log.warn("Auth service rejected internal user lookup with HTTP {}", ex.getStatusCode().value());
                throw new UpstreamServiceException("Identity verification service rejected the request");
            } catch (HttpServerErrorException | ResourceAccessException ex) {
                if (attempt > maxRetries) {
                    log.warn("Auth service unavailable after {} attempts", attempt);
                    throw new UpstreamServiceException("Identity service is temporarily unavailable", ex);
                }
                sleepQuietly(backoff.multipliedBy(attempt));
            }
        }
    }

    /**
     * Mentor lookup endpoint prepared for Phase 4.
     * Deliberately does not retry POST calls automatically.
     */
    public Optional<AuthUserIdentity> lookupMentorByEmail(String email) {
        String serviceKey = requireServiceKey();
        try {
            AuthUserIdentity identity = authRestClient.post()
                    .uri("/internal/users/mentor-lookup")
                    .header(SERVICE_KEY_HEADER, serviceKey)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of("email", email))
                    .retrieve()
                    .body(AuthUserIdentity.class);
            return Optional.ofNullable(identity);
        } catch (HttpClientErrorException ex) {
            if (ex.getStatusCode() == HttpStatus.NOT_FOUND) {
                return Optional.empty();
            }
            log.warn("Auth service rejected mentor lookup with HTTP {}", ex.getStatusCode().value());
            throw new UpstreamServiceException("Identity verification service rejected the request");
        } catch (HttpServerErrorException | ResourceAccessException ex) {
            log.warn("Auth service unavailable during mentor lookup");
            throw new UpstreamServiceException("Identity service is temporarily unavailable", ex);
        }
    }

    private String requireServiceKey() {
        String key = properties.authService().internalServiceKey();
        if (key == null || key.isBlank()) {
            throw new UpstreamServiceException("Internal service credentials are not configured");
        }
        return key;
    }

    private void sleepQuietly(Duration duration) {
        long millis = Math.max(0L, duration.toMillis());
        if (millis == 0L) {
            return;
        }
        try {
            Thread.sleep(millis);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new UpstreamServiceException("Interrupted while retrying identity lookup", ex);
        }
    }
}
