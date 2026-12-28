package com.codepulse.auth.authentication;

import com.codepulse.auth.security.JwtService;
import com.codepulse.auth.token.RefreshToken;
import com.codepulse.auth.token.RefreshTokenRepository;
import com.codepulse.auth.token.TokenHashUtil;
import com.codepulse.auth.user.entity.AccountStatus;
import com.codepulse.auth.user.entity.User;
import com.codepulse.auth.user.entity.UserRole;
import com.codepulse.auth.user.repository.UserRepository;
import com.codepulse.auth.verification.EmailVerificationToken;
import com.codepulse.auth.verification.EmailVerificationTokenRepository;
import com.codepulse.auth.verification.PasswordResetService;
import com.codepulse.auth.verification.PasswordResetTokenRepository;
import com.codepulse.auth.verification.VerificationService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import com.codepulse.auth.TestMailConfig;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import({TestMailConfig.class, AuthControllerIntegrationTest.RoleProbeConfig.class})
class AuthControllerIntegrationTest {

    @TestConfiguration
    static class RoleProbeConfig {
        @RestController
        static class RoleProbeController {
            @GetMapping("/api/test/mentor-only")
            @PreAuthorize("hasRole('MENTOR')")
            public String mentorOnly() {
                return "ok";
            }
        }
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RefreshTokenRepository refreshTokenRepository;

    @Autowired
    private EmailVerificationTokenRepository emailVerificationTokenRepository;

    @Autowired
    private PasswordResetTokenRepository passwordResetTokenRepository;

    @Autowired
    private VerificationService verificationService;

    @Autowired
    private PasswordResetService passwordResetService;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private TestMailConfig.RecordingMailSender mailSender;

    @BeforeEach
    void cleanDb() {
        refreshTokenRepository.deleteAll();
        emailVerificationTokenRepository.deleteAll();
        passwordResetTokenRepository.deleteAll();
        userRepository.deleteAll();
    }

    @Test
    void registersStudentHashesPasswordAndNeverReturnsHash() throws Exception {
        String body = """
                {
                  "name": "Alice Student",
                  "email": "  ALICE@Example.com ",
                  "password": "SecurePassword123!"
                }
                """;

        MvcResult result = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.user.email").value("alice@example.com"))
                .andExpect(jsonPath("$.user.role").value("STUDENT"))
                .andExpect(jsonPath("$.user.emailVerified").value(false))
                .andExpect(jsonPath("$.user.accountStatus").value("PENDING_VERIFICATION"))
                .andExpect(jsonPath("$.user.passwordHash").doesNotExist())
                .andReturn();

        assertFalse(result.getResponse().getContentAsString().contains("SecurePassword123!"));

        User saved = userRepository.findByEmail("alice@example.com").orElseThrow();
        assertTrue(passwordEncoder.matches("SecurePassword123!", saved.getPasswordHash()));
        assertNotEquals("SecurePassword123!", saved.getPasswordHash());
        assertEquals(1, emailVerificationTokenRepository.count());
    }

    @Test
    void preventsDuplicateEmailRegistrationAndUnauthorizedMentorRole() throws Exception {
        String payloadWithMentorRole = """
                {
                  "name": "Sneaky User",
                  "email": "sneaky@example.com",
                  "password": "SecurePassword123!",
                  "role": "MENTOR"
                }
                """;

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payloadWithMentorRole))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.user.role").value("STUDENT"));

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payloadWithMentorRole))
                .andExpect(status().isConflict());
    }

    @Test
    void rejectsInvalidRegistrationData() throws Exception {
        String invalidBody = """
                {
                  "name": "",
                  "email": "not-an-email",
                  "password": "short"
                }
                """;

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidBody))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.name").exists())
                .andExpect(jsonPath("$.fieldErrors.email").exists())
                .andExpect(jsonPath("$.fieldErrors.password").exists());
    }

    @Test
    void loginRefreshRotationLogoutAndMeWorkflow() throws Exception {
        registerUser("bob@example.com", "SecurePassword123!");

        MvcResult loginResult = loginUser("bob@example.com", "SecurePassword123!");
        JsonNode loginJson = objectMapper.readTree(loginResult.getResponse().getContentAsString());
        String accessToken = loginJson.get("accessToken").asText();
        Cookie refreshCookie = loginResult.getResponse().getCookie("cp_refresh_token");
        Cookie csrfCookie = loginResult.getResponse().getCookie("XSRF-TOKEN");

        assertNotNull(refreshCookie);
        assertTrue(refreshCookie.isHttpOnly());
        assertNotNull(csrfCookie);

        // /me requires valid JWT
        mockMvc.perform(get("/api/auth/me"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/auth/me")
                        .header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("bob@example.com"))
                .andExpect(jsonPath("$.role").value("STUDENT"));

        // Raw refresh token must NOT be stored in DB — only SHA-256 hash
        RefreshToken storedToken = refreshTokenRepository.findAll().get(0);
        assertNotEquals(refreshCookie.getValue(), storedToken.getTokenHash());
        assertEquals(TokenHashUtil.sha256Hex(refreshCookie.getValue()), storedToken.getTokenHash());

        // CSRF protection rejects refresh without X-XSRF-TOKEN header
        mockMvc.perform(post("/api/auth/refresh")
                        .cookie(refreshCookie, csrfCookie))
                .andExpect(status().isForbidden());

        // CSRF protection rejects disallowed Origin
        mockMvc.perform(post("/api/auth/refresh")
                        .header("Origin", "https://attacker.example")
                        .header("X-XSRF-TOKEN", csrfCookie.getValue())
                        .cookie(refreshCookie, csrfCookie))
                .andExpect(status().isForbidden());

        // Valid refresh rotates token
        MvcResult refreshResult = mockMvc.perform(post("/api/auth/refresh")
                        .header("Origin", "http://localhost:5173")
                        .header("X-XSRF-TOKEN", csrfCookie.getValue())
                        .cookie(refreshCookie, csrfCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andReturn();

        Cookie newRefreshCookie = refreshResult.getResponse().getCookie("cp_refresh_token");
        Cookie newCsrfCookie = refreshResult.getResponse().getCookie("XSRF-TOKEN");
        assertNotNull(newRefreshCookie);
        assertNotEquals(refreshCookie.getValue(), newRefreshCookie.getValue());

        // Reusing revoked old refresh token fails with 401
        mockMvc.perform(post("/api/auth/refresh")
                        .header("Origin", "http://localhost:5173")
                        .header("X-XSRF-TOKEN", newCsrfCookie.getValue())
                        .cookie(refreshCookie, newCsrfCookie))
                .andExpect(status().isUnauthorized());

        // Logout requires authentication
        mockMvc.perform(post("/api/auth/logout")
                        .header("X-XSRF-TOKEN", newCsrfCookie.getValue())
                        .cookie(newRefreshCookie, newCsrfCookie))
                .andExpect(status().isUnauthorized());

        // Valid logout revokes token and clears cookie
        String newAccessToken = objectMapper.readTree(refreshResult.getResponse().getContentAsString())
                .get("accessToken").asText();
        MvcResult logoutResult = mockMvc.perform(post("/api/auth/logout")
                        .header("Authorization", "Bearer " + newAccessToken)
                        .header("X-XSRF-TOKEN", newCsrfCookie.getValue())
                        .cookie(newRefreshCookie, newCsrfCookie))
                .andExpect(status().isOk())
                .andReturn();

        Cookie cleared = logoutResult.getResponse().getCookie("cp_refresh_token");
        assertNotNull(cleared);
        assertEquals(0, cleared.getMaxAge());

        // Logged-out refresh token is rejected
        mockMvc.perform(post("/api/auth/refresh")
                        .header("X-XSRF-TOKEN", newCsrfCookie.getValue())
                        .cookie(newRefreshCookie, newCsrfCookie))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void loginRejectsWrongPasswordWithGenericMessageAndBlocksDisabledAccount() throws Exception {
        registerUser("carol@example.com", "SecurePassword123!");

        String wrongPassMsg = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"carol@example.com\",\"password\":\"WrongPass123!\"}"))
                .andExpect(status().isUnauthorized())
                .andReturn().getResponse().getContentAsString();

        String unknownEmailMsg = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"nobody@example.com\",\"password\":\"WrongPass123!\"}"))
                .andExpect(status().isUnauthorized())
                .andReturn().getResponse().getContentAsString();

        assertEquals(
                objectMapper.readTree(wrongPassMsg).get("message").asText(),
                objectMapper.readTree(unknownEmailMsg).get("message").asText()
        );

        User carol = userRepository.findByEmail("carol@example.com").orElseThrow();
        carol.updateAccountStatus(AccountStatus.DISABLED, Instant.now());
        userRepository.save(carol);

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"carol@example.com\",\"password\":\"SecurePassword123!\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void verifiesEmailPreventsReuseAndRejectsExpiredToken() throws Exception {
        registerUser("dave@example.com", "SecurePassword123!");
        User dave = userRepository.findByEmail("dave@example.com").orElseThrow();

        // Expired token rejected
        String expiredRaw = TokenHashUtil.generateRawToken();
        emailVerificationTokenRepository.save(new EmailVerificationToken(
                dave,
                TokenHashUtil.sha256Hex(expiredRaw),
                Instant.now().minus(1, ChronoUnit.HOURS),
                Instant.now().minus(2, ChronoUnit.HOURS)
        ));
        mockMvc.perform(post("/api/auth/verify-email")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"token\":\"" + expiredRaw + "\"}"))
                .andExpect(status().isUnauthorized());

        // Valid token succeeds once
        String validRaw = verificationService.issueVerificationToken(dave);
        mockMvc.perform(post("/api/auth/verify-email")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"token\":\"" + validRaw + "\"}"))
                .andExpect(status().isOk());

        User verified = userRepository.findByEmail("dave@example.com").orElseThrow();
        assertTrue(verified.isEmailVerified());
        assertEquals(AccountStatus.ACTIVE, verified.getAccountStatus());

        // Token reuse rejected
        mockMvc.perform(post("/api/auth/verify-email")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"token\":\"" + validRaw + "\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void passwordResetUpdatesHashRevokesRefreshTokensAndPreventsEnumeration() throws Exception {
        registerUser("eve@example.com", "OldPassword123!");
        MvcResult loginResult = loginUser("eve@example.com", "OldPassword123!");
        Cookie refreshCookie = loginResult.getResponse().getCookie("cp_refresh_token");
        Cookie csrfCookie = loginResult.getResponse().getCookie("XSRF-TOKEN");

        // Forgot password returns identical message for existing and non-existing email
        String existingResp = mockMvc.perform(post("/api/auth/forgot-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"eve@example.com\"}"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        String missingResp = mockMvc.perform(post("/api/auth/forgot-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"ghost@example.com\"}"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        assertEquals(existingResp, missingResp);

        User eve = userRepository.findByEmail("eve@example.com").orElseThrow();
        String resetToken = passwordResetService.issueResetToken(eve);

        mockMvc.perform(post("/api/auth/reset-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"token\":\"" + resetToken + "\",\"newPassword\":\"NewPassword456!\"}"))
                .andExpect(status().isOk());

        // Old refresh token was revoked after password reset
        mockMvc.perform(post("/api/auth/refresh")
                        .header("X-XSRF-TOKEN", csrfCookie.getValue())
                        .cookie(refreshCookie, csrfCookie))
                .andExpect(status().isUnauthorized());

        // Old password fails, new password succeeds
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"eve@example.com\",\"password\":\"OldPassword123!\"}"))
                .andExpect(status().isUnauthorized());
        loginUser("eve@example.com", "NewPassword456!");
    }

    @Test
    void enforcesRoleBasedAccessRestrictions() throws Exception {
        User student = new User(
                "Student One", "s1@example.com", passwordEncoder.encode("SecurePassword123!"),
                UserRole.STUDENT, true, AccountStatus.ACTIVE, Instant.now()
        );
        User mentor = new User(
                "Mentor One", "m1@example.com", passwordEncoder.encode("SecurePassword123!"),
                UserRole.MENTOR, true, AccountStatus.ACTIVE, Instant.now()
        );
        userRepository.save(student);
        userRepository.save(mentor);

        String studentToken = jwtService.issueAccessToken(student).tokenValue();
        String mentorToken = jwtService.issueAccessToken(mentor).tokenValue();

        mockMvc.perform(get("/api/test/mentor-only")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/test/mentor-only")
                        .header("Authorization", "Bearer " + mentorToken))
                .andExpect(status().isOk());
    }

    private void registerUser(String email, String password) throws Exception {
        String body = "{\"name\":\"Test User\",\"email\":\"" + email + "\",\"password\":\"" + password + "\"}";
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated());
    }

    private MvcResult loginUser(String email, String password) throws Exception {
        String body = "{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}";
        return mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andReturn();
    }
}
