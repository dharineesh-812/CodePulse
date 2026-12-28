package com.codepulse.core.student;

import com.codepulse.core.TestRsaJwtConfig;
import com.codepulse.core.exception.UpstreamServiceException;
import com.codepulse.core.integration.auth.AuthServiceClient;
import com.codepulse.core.integration.auth.AuthUserIdentity;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.client.RestClient;

import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import({TestRsaJwtConfig.class, StudentProfileIntegrationTest.FakeAuthClientConfig.class})
class StudentProfileIntegrationTest {

    @TestConfiguration
    static class FakeAuthClientConfig {
        @Bean
        @Primary
        public FakeAuthServiceClient fakeAuthServiceClient() {
            return new FakeAuthServiceClient();
        }
    }

    static class FakeAuthServiceClient extends AuthServiceClient {
        final Map<String, AuthUserIdentity> users = new ConcurrentHashMap<>();
        final AtomicBoolean failUpstream = new AtomicBoolean(false);

        FakeAuthServiceClient() {
            super(RestClient.create(), null);
        }

        @Override
        public Optional<AuthUserIdentity> getUserById(String userId) {
            if (failUpstream.get()) {
                throw new UpstreamServiceException("Identity service is temporarily unavailable");
            }
            return Optional.ofNullable(users.get(userId));
        }

        void reset() {
            users.clear();
            failUpstream.set(false);
        }
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtEncoder jwtEncoder;

    @Autowired
    private StudentProfileRepository repository;

    @Autowired
    private FakeAuthServiceClient fakeAuthClient;

    @BeforeEach
    void setUp() {
        repository.deleteAll();
        fakeAuthClient.reset();
    }

    @Test
    void rejectsMissingExpiredWrongKeyWrongIssuerWrongAudienceAndWrongRoleJwts() throws Exception {
        Instant now = Instant.now();
        String studentId = "user-student-1";

        mockMvc.perform(get("/api/student/profile"))
                .andExpect(status().isUnauthorized());

        String expired = TestRsaJwtConfig.mintToken(jwtEncoder, studentId, "STUDENT",
                "codepulse-auth", "codepulse-api", now.minus(Duration.ofHours(2)), now.minus(Duration.ofHours(1)));
        mockMvc.perform(get("/api/student/profile").header("Authorization", "Bearer " + expired))
                .andExpect(status().isUnauthorized());

        KeyPair other = KeyPairGenerator.getInstance("RSA").generateKeyPair();
        JwtEncoder attackerEncoder = TestRsaJwtConfig.createEncoder(
                (RSAPublicKey) other.getPublic(), (RSAPrivateKey) other.getPrivate());
        String forged = TestRsaJwtConfig.mintToken(attackerEncoder, studentId, "STUDENT",
                "codepulse-auth", "codepulse-api", now, now.plus(Duration.ofMinutes(15)));
        mockMvc.perform(get("/api/student/profile").header("Authorization", "Bearer " + forged))
                .andExpect(status().isUnauthorized());

        String wrongIss = TestRsaJwtConfig.mintToken(jwtEncoder, studentId, "STUDENT",
                "wrong-issuer", "codepulse-api", now, now.plus(Duration.ofMinutes(15)));
        mockMvc.perform(get("/api/student/profile").header("Authorization", "Bearer " + wrongIss))
                .andExpect(status().isUnauthorized());

        String wrongAud = TestRsaJwtConfig.mintToken(jwtEncoder, studentId, "STUDENT",
                "codepulse-auth", "wrong-aud", now, now.plus(Duration.ofMinutes(15)));
        mockMvc.perform(get("/api/student/profile").header("Authorization", "Bearer " + wrongAud))
                .andExpect(status().isUnauthorized());

        String missingSub = TestRsaJwtConfig.mintToken(jwtEncoder, "", "STUDENT",
                "codepulse-auth", "codepulse-api", now, now.plus(Duration.ofMinutes(15)));
        mockMvc.perform(get("/api/student/profile").header("Authorization", "Bearer " + missingSub))
                .andExpect(status().isUnauthorized());

        String invalidRole = TestRsaJwtConfig.mintToken(jwtEncoder, studentId, "ADMIN",
                "codepulse-auth", "codepulse-api", now, now.plus(Duration.ofMinutes(15)));
        mockMvc.perform(get("/api/student/profile").header("Authorization", "Bearer " + invalidRole))
                .andExpect(status().isUnauthorized());

        String mentorToken = TestRsaJwtConfig.mintToken(jwtEncoder, "user-mentor-1", "MENTOR",
                "codepulse-auth", "codepulse-api", now, now.plus(Duration.ofMinutes(15)));
        mockMvc.perform(get("/api/student/profile").header("Authorization", "Bearer " + mentorToken))
                .andExpect(status().isForbidden());
    }

    @Test
    void returnsProfileNotFoundBeforeCreationAndCreatesIdempotently() throws Exception {
        String studentId = "student-uuid-100";
        String token = validStudentToken(studentId);
        fakeAuthClient.users.put(studentId, new AuthUserIdentity(
                studentId, "Alice", "alice@example.com", "STUDENT", true, "ACTIVE"
        ));

        mockMvc.perform(get("/api/student/profile")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("PROFILE_NOT_FOUND"));

        String payload = """
                {
                  "leetcodeUsername": "alice_lc",
                  "leetcodeEmailEnabled": true,
                  "gfgEmailEnabled": false
                }
                """;

        // First call creates profile (201)
        mockMvc.perform(post("/api/student/profile")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.userId").value(studentId))
                .andExpect(jsonPath("$.leetcodeUsername").value("alice_lc"))
                .andExpect(jsonPath("$.leetcodeUsernameVerified").value(false))
                .andExpect(jsonPath("$.leetcodeEmailEnabled").value(true))
                .andExpect(jsonPath("$.gfgEmailEnabled").value(false))
                .andExpect(jsonPath("$.onboardingCompleted").value(true));

        // Equivalent repeat returns existing profile idempotently (200)
        mockMvc.perform(post("/api/student/profile")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.userId").value(studentId));

        // Incompatible duplicate creation returns 409 Conflict
        mockMvc.perform(post("/api/student/profile")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"leetcodeUsername\":\"other_lc\",\"leetcodeEmailEnabled\":false,\"gfgEmailEnabled\":false}"))
                .andExpect(status().isConflict());
    }

    @Test
    void blocksClientControlledUserIdUnverifiedSubscriptionsDisabledAccountsAndUpstreamFailure() throws Exception {
        String studentId = "student-uuid-200";
        String token = validStudentToken(studentId);

        // Client-supplied userId is rejected (400)
        mockMvc.perform(post("/api/student/profile")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"userId\":\"other-user\",\"leetcodeUsername\":\"bob_lc\"}"))
                .andExpect(status().isBadRequest());

        // Upstream Auth Service outage -> 503
        fakeAuthClient.failUpstream.set(true);
        mockMvc.perform(post("/api/student/profile")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"leetcodeUsername\":\"bob_lc\"}"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.code").value("UPSTREAM_UNAVAILABLE"));
        fakeAuthClient.failUpstream.set(false);

        // Unverified student cannot enable daily emails (400)
        fakeAuthClient.users.put(studentId, new AuthUserIdentity(
                studentId, "Bob", "bob@example.com", "STUDENT", false, "PENDING_VERIFICATION"
        ));
        mockMvc.perform(post("/api/student/profile")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"leetcodeUsername\":\"bob_lc\",\"leetcodeEmailEnabled\":true,\"gfgEmailEnabled\":false}"))
                .andExpect(status().isBadRequest());

        // Unverified student can create profile with subscriptions disabled
        mockMvc.perform(post("/api/student/profile")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"leetcodeUsername\":\"bob_lc\",\"leetcodeEmailEnabled\":false,\"gfgEmailEnabled\":false}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.leetcodeEmailEnabled").value(false))
                .andExpect(jsonPath("$.gfgEmailEnabled").value(false));

        // Partial PATCH updates only supplied field
        mockMvc.perform(patch("/api/student/profile")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"leetcodeUsername\":\"bob_updated\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.leetcodeUsername").value("bob_updated"))
                .andExpect(jsonPath("$.leetcodeEmailEnabled").value(false))
                .andExpect(jsonPath("$.gfgEmailEnabled").value(false));

        // PATCH rejects ownership modification attempt
        mockMvc.perform(patch("/api/student/profile")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"userId\":\"hijacked\"}"))
                .andExpect(status().isBadRequest());

        // Once email verified, PATCH enables subscriptions independently
        fakeAuthClient.users.put(studentId, new AuthUserIdentity(
                studentId, "Bob", "bob@example.com", "STUDENT", true, "ACTIVE"
        ));
        mockMvc.perform(patch("/api/student/profile")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"gfgEmailEnabled\":true}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.leetcodeEmailEnabled").value(false))
                .andExpect(jsonPath("$.gfgEmailEnabled").value(true))
                .andExpect(jsonPath("$.emailVerified").value(true));

        // Disabled account rejected during creation
        String disabledId = "student-disabled-300";
        fakeAuthClient.users.put(disabledId, new AuthUserIdentity(
                disabledId, "Disabled", "d@example.com", "STUDENT", true, "DISABLED"
        ));
        mockMvc.perform(post("/api/student/profile")
                        .header("Authorization", "Bearer " + validStudentToken(disabledId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"leetcodeUsername\":\"disabled_lc\"}"))
                .andExpect(status().isForbidden());
    }

    private String validStudentToken(String userId) {
        Instant now = Instant.now();
        return TestRsaJwtConfig.mintToken(jwtEncoder, userId, "STUDENT",
                "codepulse-auth", "codepulse-api", now, now.plus(Duration.ofMinutes(15)));
    }
}
