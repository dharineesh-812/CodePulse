package com.codepulse.core.integration.auth;

import com.codepulse.core.config.CoreProperties;
import com.codepulse.core.exception.UpstreamServiceException;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.time.Duration;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withResourceNotFound;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class AuthServiceClientTest {

    @Test
    void retriesSafeGetOnTransientServerErrorAndSendsServiceKey() {
        RestClient.Builder builder = RestClient.builder().baseUrl("http://auth.local");
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        AuthServiceClient client = new AuthServiceClient(builder.build(), props(2));

        server.expect(requestTo("http://auth.local/internal/users/u1"))
                .andExpect(method(HttpMethod.GET))
                .andExpect(header(AuthServiceClient.SERVICE_KEY_HEADER, "secret-key"))
                .andRespond(withServerError());

        server.expect(requestTo("http://auth.local/internal/users/u1"))
                .andExpect(method(HttpMethod.GET))
                .andExpect(header(AuthServiceClient.SERVICE_KEY_HEADER, "secret-key"))
                .andRespond(withSuccess(
                        "{\"userId\":\"u1\",\"name\":\"Alice\",\"email\":\"a@example.com\",\"role\":\"STUDENT\",\"emailVerified\":true,\"accountStatus\":\"ACTIVE\"}",
                        MediaType.APPLICATION_JSON
                ));

        Optional<AuthUserIdentity> result = client.getUserById("u1");
        assertTrue(result.isPresent());
        assertEquals("u1", result.get().userId());
        server.verify();
    }

    @Test
    void returnsEmptyOn404WithoutRetrying() {
        RestClient.Builder builder = RestClient.builder().baseUrl("http://auth.local");
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        AuthServiceClient client = new AuthServiceClient(builder.build(), props(2));

        server.expect(requestTo("http://auth.local/internal/users/missing"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withResourceNotFound());

        assertTrue(client.getUserById("missing").isEmpty());
        server.verify();
    }

    @Test
    void doesNotRetryPostMentorLookupOnServerError() {
        RestClient.Builder builder = RestClient.builder().baseUrl("http://auth.local");
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        AuthServiceClient client = new AuthServiceClient(builder.build(), props(3));

        server.expect(requestTo("http://auth.local/internal/users/mentor-lookup"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header(AuthServiceClient.SERVICE_KEY_HEADER, "secret-key"))
                .andRespond(withServerError());

        assertThrows(UpstreamServiceException.class, () -> client.lookupMentorByEmail("m@example.com"));
        server.verify();
    }

    private CoreProperties props(int maxRetries) {
        return new CoreProperties(
                "http://localhost:5173",
                List.of("http://localhost:5173"),
                new CoreProperties.AuthServiceClientProperties(
                        "http://auth.local",
                        "secret-key",
                        Duration.ofSeconds(1),
                        Duration.ofSeconds(1),
                        maxRetries,
                        Duration.ZERO
                ),
                new CoreProperties.JwtProperties("codepulse-auth", "codepulse-api", "")
        );
    }
}
