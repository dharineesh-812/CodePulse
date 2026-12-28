package com.codepulse.auth.user.controller;

import com.codepulse.auth.TestMailConfig;
import com.codepulse.auth.security.InternalServiceKeyFilter;
import com.codepulse.auth.security.JwtService;
import com.codepulse.auth.user.entity.AccountStatus;
import com.codepulse.auth.user.entity.User;
import com.codepulse.auth.user.entity.UserRole;
import com.codepulse.auth.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(TestMailConfig.class)
class InternalUserControllerTest {

    private static final String SERVICE_KEY = "test-internal-service-key";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtService jwtService;

    private User student;
    private User mentor;

    @BeforeEach
    void setUp() {
        userRepository.deleteAll();
        student = userRepository.save(new User(
                "Alice Student", "alice@example.com", passwordEncoder.encode("SecurePass123!"),
                UserRole.STUDENT, true, AccountStatus.ACTIVE, Instant.now()
        ));
        mentor = userRepository.save(new User(
                "Bob Mentor", "bob@example.com", passwordEncoder.encode("SecurePass123!"),
                UserRole.MENTOR, true, AccountStatus.ACTIVE, Instant.now()
        ));
    }

    @Test
    void rejectsMissingWrongOrUserJwtCredentials() throws Exception {
        String userJwt = jwtService.issueAccessToken(student).tokenValue();

        mockMvc.perform(get("/internal/users/" + student.getId()))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/internal/users/" + student.getId())
                        .header(InternalServiceKeyFilter.SERVICE_KEY_HEADER, "wrong-key"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/internal/users/" + student.getId())
                        .header("Authorization", "Bearer " + userJwt))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void returnsSafeIdentityProjectionWithoutSecrets() throws Exception {
        mockMvc.perform(get("/internal/users/" + student.getId())
                        .header(InternalServiceKeyFilter.SERVICE_KEY_HEADER, SERVICE_KEY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.userId").value(student.getId()))
                .andExpect(jsonPath("$.name").value("Alice Student"))
                .andExpect(jsonPath("$.email").value("alice@example.com"))
                .andExpect(jsonPath("$.role").value("STUDENT"))
                .andExpect(jsonPath("$.emailVerified").value(true))
                .andExpect(jsonPath("$.accountStatus").value("ACTIVE"))
                .andExpect(jsonPath("$.passwordHash").doesNotExist());
    }

    @Test
    void mentorLookupReturnsOnlyMentorAccounts() throws Exception {
        mockMvc.perform(post("/internal/users/mentor-lookup")
                        .header(InternalServiceKeyFilter.SERVICE_KEY_HEADER, SERVICE_KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"  BOB@Example.com \"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.userId").value(mentor.getId()))
                .andExpect(jsonPath("$.role").value("MENTOR"))
                .andExpect(jsonPath("$.passwordHash").doesNotExist());

        // Must NOT expose STUDENT accounts through mentor-lookup
        mockMvc.perform(post("/internal/users/mentor-lookup")
                        .header(InternalServiceKeyFilter.SERVICE_KEY_HEADER, SERVICE_KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"alice@example.com\"}"))
                .andExpect(status().isNotFound());
    }
}
