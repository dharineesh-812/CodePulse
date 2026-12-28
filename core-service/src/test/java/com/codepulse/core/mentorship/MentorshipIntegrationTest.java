package com.codepulse.core.mentorship;

import com.codepulse.core.TestRsaJwtConfig;
import com.codepulse.core.exception.UpstreamServiceException;
import com.codepulse.core.integration.auth.AuthServiceClient;
import com.codepulse.core.integration.auth.AuthUserIdentity;
import com.codepulse.core.mentorship.repository.MentorStudentRepository;
import com.codepulse.core.mentorship.service.MentorshipAuthorizationService;
import com.codepulse.core.student.StudentProfile;
import com.codepulse.core.student.StudentProfileRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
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
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.web.client.RestClient;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import({TestRsaJwtConfig.class, MentorshipIntegrationTest.FakeAuthConfig.class})
class MentorshipIntegrationTest {

    @TestConfiguration
    static class FakeAuthConfig {
        @Bean
        @Primary
        public FakeAuthClient fakeAuthClient() {
            return new FakeAuthClient();
        }
    }

    static class FakeAuthClient extends AuthServiceClient {
        final Map<String, AuthUserIdentity> byId = new ConcurrentHashMap<>();
        final Map<String, AuthUserIdentity> byEmail = new ConcurrentHashMap<>();
        final AtomicBoolean failUpstream = new AtomicBoolean(false);

        FakeAuthClient() {
            super(RestClient.create(), null);
        }

        void register(AuthUserIdentity identity) {
            byId.put(identity.userId(), identity);
            byEmail.put(identity.email().toLowerCase(), identity);
        }

        void reset() {
            byId.clear();
            byEmail.clear();
            failUpstream.set(false);
        }

        @Override
        public Optional<AuthUserIdentity> getUserById(String userId) {
            if (failUpstream.get()) {
                throw new UpstreamServiceException("Identity service is temporarily unavailable");
            }
            return Optional.ofNullable(byId.get(userId));
        }

        @Override
        public Optional<AuthUserIdentity> lookupMentorByEmail(String email) {
            if (failUpstream.get()) {
                throw new UpstreamServiceException("Identity service is temporarily unavailable");
            }
            AuthUserIdentity found = byEmail.get(email.trim().toLowerCase());
            if (found == null || !"MENTOR".equals(found.role())) {
                return Optional.empty();
            }
            return Optional.of(found);
        }
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private JwtEncoder jwtEncoder;

    @Autowired
    private StudentProfileRepository studentRepo;

    @Autowired
    private MentorStudentRepository mentorshipRepo;

    @Autowired
    private MentorshipAuthorizationService authorizationService;

    @Autowired
    private FakeAuthClient authClient;

    private AuthUserIdentity studentA;
    private AuthUserIdentity studentB;
    private AuthUserIdentity mentorA;
    private AuthUserIdentity mentorB;
    private AuthUserIdentity unverifiedMentor;
    private AuthUserIdentity disabledMentor;

    @BeforeEach
    void setUp() {
        mentorshipRepo.deleteAll();
        studentRepo.deleteAll();
        authClient.reset();

        String suffix = UUID.randomUUID().toString().substring(0, 8);
        studentA = new AuthUserIdentity("stu-a-" + suffix, "Student Alpha", "sa-" + suffix + "@example.com", "STUDENT", true, "ACTIVE");
        studentB = new AuthUserIdentity("stu-b-" + suffix, "Student Beta", "sb-" + suffix + "@example.com", "STUDENT", true, "ACTIVE");
        mentorA = new AuthUserIdentity("men-a-" + suffix, "Mentor Alpha", "ma-" + suffix + "@example.com", "MENTOR", true, "ACTIVE");
        mentorB = new AuthUserIdentity("men-b-" + suffix, "Mentor Beta", "mb-" + suffix + "@example.com", "MENTOR", true, "ACTIVE");
        unverifiedMentor = new AuthUserIdentity("men-u-" + suffix, "Unverified Mentor", "mu-" + suffix + "@example.com", "MENTOR", false, "PENDING_VERIFICATION");
        disabledMentor = new AuthUserIdentity("men-d-" + suffix, "Disabled Mentor", "md-" + suffix + "@example.com", "MENTOR", true, "DISABLED");

        authClient.register(studentA);
        authClient.register(studentB);
        authClient.register(mentorA);
        authClient.register(mentorB);
        authClient.register(unverifiedMentor);
        authClient.register(disabledMentor);
    }

    @Test
    void validatesProfileEligibilityMentorChecksAndUpstreamFailure() throws Exception {
        String tokenA = token(studentA);

        // Incomplete student profile
        mockMvc.perform(post("/api/student/mentor/request")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"mentorEmail\":\"" + mentorA.email() + "\"}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("PROFILE_NOT_FOUND"));

        createProfile(studentA, "alpha_lc");

        // Invalid email format
        mockMvc.perform(post("/api/student/mentor/request")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"mentorEmail\":\"not-an-email\"}"))
                .andExpect(status().isBadRequest());

        // Nonexistent mentor
        mockMvc.perform(post("/api/student/mentor/request")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"mentorEmail\":\"nobody@example.com\"}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("MENTOR_NOT_AVAILABLE"));

        // Student account used as mentor
        mockMvc.perform(post("/api/student/mentor/request")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"mentorEmail\":\"" + studentB.email() + "\"}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("MENTOR_NOT_AVAILABLE"));

        // Self-request rejected
        mockMvc.perform(post("/api/student/mentor/request")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"mentorEmail\":\"" + studentA.email() + "\"}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("MENTOR_NOT_AVAILABLE"));

        // Unverified mentor
        mockMvc.perform(post("/api/student/mentor/request")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"mentorEmail\":\"" + unverifiedMentor.email() + "\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("MENTOR_NOT_ELIGIBLE"));

        // Disabled mentor
        mockMvc.perform(post("/api/student/mentor/request")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"mentorEmail\":\"" + disabledMentor.email() + "\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("MENTOR_NOT_ELIGIBLE"));

        // Upstream Auth Service outage -> 503
        authClient.failUpstream.set(true);
        mockMvc.perform(post("/api/student/mentor/request")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"mentorEmail\":\"" + mentorA.email() + "\"}"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.code").value("UPSTREAM_UNAVAILABLE"));
    }

    @Test
    void fullEndToEndMentorshipLifecycleAuthorizationAndSwitching() throws Exception {
        StudentProfile profileA = createProfile(studentA, "alpha_lc");
        StudentProfile profileB = createProfile(studentB, "beta_lc");

        String tokenStuA = token(studentA);
        String tokenStuB = token(studentB);
        String tokenMenA = token(mentorA);
        String tokenMenB = token(mentorB);

        // Initial empty state
        mockMvc.perform(get("/api/student/mentor").header("Authorization", "Bearer " + tokenStuA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.currentStatus").value("NONE"));

        // Student A requests Mentor A
        MvcResult createRes = mockMvc.perform(post("/api/student/mentor/request")
                        .header("Authorization", "Bearer " + tokenStuA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"mentorEmail\":\"" + mentorA.email() + "\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andReturn();
        String requestIdA = json(createRes).get("id").asText();

        // Duplicate pending request rejected
        mockMvc.perform(post("/api/student/mentor/request")
                        .header("Authorization", "Bearer " + tokenStuA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"mentorEmail\":\"" + mentorB.email() + "\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("PENDING_REQUEST_EXISTS"));

        // Mentor A sees pending request; Mentor B does not
        mockMvc.perform(get("/api/mentor/requests").header("Authorization", "Bearer " + tokenMenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.items[0].leetcodeUsername").value("alpha_lc"));

        mockMvc.perform(get("/api/mentor/requests").header("Authorization", "Bearer " + tokenMenB))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(0));

        // Unauthorized accept / reject by Mentor B and unauthorized cancel by Student B
        mockMvc.perform(patch("/api/mentor/requests/" + requestIdA + "/accept")
                        .header("Authorization", "Bearer " + tokenMenB))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("ACCESS_DENIED"));

        mockMvc.perform(patch("/api/mentor/requests/" + requestIdA + "/reject")
                        .header("Authorization", "Bearer " + tokenMenB))
                .andExpect(status().isForbidden());

        mockMvc.perform(delete("/api/student/mentor/requests/" + requestIdA)
                        .header("Authorization", "Bearer " + tokenStuB))
                .andExpect(status().isForbidden());

        // Mentor A accepts request
        mockMvc.perform(patch("/api/mentor/requests/" + requestIdA + "/accept")
                        .header("Authorization", "Bearer " + tokenMenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACCEPTED"));

        assertTrue(authorizationService.canAccessStudent(mentorA.userId(), profileA.getId()));
        assertFalse(authorizationService.canAccessStudent(mentorA.userId(), profileB.getId()));

        // Invalid transition: cannot accept again or cancel accepted request
        mockMvc.perform(patch("/api/mentor/requests/" + requestIdA + "/accept")
                        .header("Authorization", "Bearer " + tokenMenA))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("INVALID_MENTORSHIP_TRANSITION"));

        mockMvc.perform(delete("/api/student/mentor/requests/" + requestIdA)
                        .header("Authorization", "Bearer " + tokenStuA))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("INVALID_MENTORSHIP_TRANSITION"));

        // Requesting another mentor while active fails
        mockMvc.perform(post("/api/student/mentor/request")
                        .header("Authorization", "Bearer " + tokenStuA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"mentorEmail\":\"" + mentorB.email() + "\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("ACTIVE_MENTOR_EXISTS"));

        // Mentor A sees Student A (searchable) and can view profile, but denied Student B
        mockMvc.perform(get("/api/mentor/students?search=alpha")
                        .header("Authorization", "Bearer " + tokenMenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.items[0].leetcodeUsername").value("alpha_lc"));

        mockMvc.perform(get("/api/mentor/students/" + profileA.getId())
                        .header("Authorization", "Bearer " + tokenMenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.leetcodeUsername").value("alpha_lc"));

        mockMvc.perform(get("/api/mentor/students/" + profileB.getId())
                        .header("Authorization", "Bearer " + tokenMenA))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("ACCESS_DENIED"));

        // Student A removes Mentor A -> immediate revocation
        mockMvc.perform(delete("/api/student/mentor")
                        .header("Authorization", "Bearer " + tokenStuA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("REVOKED"));

        assertFalse(authorizationService.canAccessStudent(mentorA.userId(), profileA.getId()));
        mockMvc.perform(get("/api/mentor/students/" + profileA.getId())
                        .header("Authorization", "Bearer " + tokenMenA))
                .andExpect(status().isForbidden());

        // Switch to Mentor B
        MvcResult reqB = mockMvc.perform(post("/api/student/mentor/request")
                        .header("Authorization", "Bearer " + tokenStuA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"mentorEmail\":\"" + mentorB.email() + "\"}"))
                .andExpect(status().isCreated())
                .andReturn();
        String reqBId = json(reqB).get("id").asText();

        mockMvc.perform(patch("/api/mentor/requests/" + reqBId + "/accept")
                        .header("Authorization", "Bearer " + tokenMenB))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACCEPTED"));

        // Student A appears only in Mentor B's active list
        mockMvc.perform(get("/api/mentor/students").header("Authorization", "Bearer " + tokenMenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(0));

        mockMvc.perform(get("/api/mentor/students").header("Authorization", "Bearer " + tokenMenB))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1));

        // Mentor B ends mentorship -> immediate revocation
        mockMvc.perform(delete("/api/mentor/students/" + profileA.getId())
                        .header("Authorization", "Bearer " + tokenMenB))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("REVOKED"));

        mockMvc.perform(get("/api/mentor/students/" + profileA.getId())
                        .header("Authorization", "Bearer " + tokenMenB))
                .andExpect(status().isForbidden());

        // Paginated history contains both records
        mockMvc.perform(get("/api/student/mentor/history?page=0&size=10")
                        .header("Authorization", "Bearer " + tokenStuA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(2));
    }

    @Test
    void supportsCancellationAndRejectionWorkflows() throws Exception {
        createProfile(studentA, "alpha_lc");
        String tokenStuA = token(studentA);
        String tokenMenA = token(mentorA);

        // Request -> Cancel
        MvcResult first = mockMvc.perform(post("/api/student/mentor/request")
                        .header("Authorization", "Bearer " + tokenStuA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"mentorEmail\":\"" + mentorA.email() + "\"}"))
                .andExpect(status().isCreated())
                .andReturn();
        String firstId = json(first).get("id").asText();

        mockMvc.perform(delete("/api/student/mentor/requests/" + firstId)
                        .header("Authorization", "Bearer " + tokenStuA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"));

        // Re-request -> Reject
        MvcResult second = mockMvc.perform(post("/api/student/mentor/request")
                        .header("Authorization", "Bearer " + tokenStuA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"mentorEmail\":\"" + mentorA.email() + "\"}"))
                .andExpect(status().isCreated())
                .andReturn();
        String secondId = json(second).get("id").asText();

        mockMvc.perform(patch("/api/mentor/requests/" + secondId + "/reject")
                        .header("Authorization", "Bearer " + tokenMenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("REJECTED"));

        mockMvc.perform(get("/api/student/mentor").header("Authorization", "Bearer " + tokenStuA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.currentStatus").value("REJECTED"));
    }

    private StudentProfile createProfile(AuthUserIdentity student, String leetcodeUsername) {
        return studentRepo.saveAndFlush(new StudentProfile(
                student.userId(),
                student.name(),
                student.email(),
                leetcodeUsername,
                true,
                false,
                false,
                true,
                Instant.now()
        ));
    }

    private String token(AuthUserIdentity identity) {
        Instant now = Instant.now();
        return TestRsaJwtConfig.mintToken(
                jwtEncoder,
                identity.userId(),
                identity.role(),
                "codepulse-auth",
                "codepulse-api",
                now,
                now.plus(Duration.ofMinutes(15))
        );
    }

    private JsonNode json(MvcResult result) throws Exception {
        return objectMapper.readTree(result.getResponse().getContentAsString());
    }
}
