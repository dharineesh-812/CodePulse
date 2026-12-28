package com.codepulse.core.question;

import com.codepulse.core.TestRsaJwtConfig;
import com.codepulse.core.integration.common.ContentAvailability;
import com.codepulse.core.integration.common.ExternalApiException;
import com.codepulse.core.integration.common.NormalizedDailyQuestion;
import com.codepulse.core.integration.common.QuestionDifficulty;
import com.codepulse.core.integration.common.QuestionPlatform;
import com.codepulse.core.integration.geeksforgeeks.service.GeeksForGeeksService;
import com.codepulse.core.integration.leetcode.dto.LeetCodeProfileStats;
import com.codepulse.core.integration.leetcode.dto.LeetCodeProfileVerificationResult;
import com.codepulse.core.integration.leetcode.service.LeetCodeService;
import com.codepulse.core.question.repository.DailyQuestionRepository;
import com.codepulse.core.question.service.DailyQuestionService;
import com.codepulse.core.student.StudentProfile;
import com.codepulse.core.student.StudentProfileRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import({TestRsaJwtConfig.class, DailyQuestionAndVerificationIntegrationTest.StubPlatformConfig.class})
class DailyQuestionAndVerificationIntegrationTest {

    @TestConfiguration
    static class StubPlatformConfig {
        @Bean
        @Primary
        public FakeLeetCodeService fakeLeetCodeService() {
            return new FakeLeetCodeService();
        }

        @Bean
        @Primary
        public FakeGfgService fakeGfgService() {
            return new FakeGfgService();
        }
    }

    static class FakeLeetCodeService extends LeetCodeService {
        final AtomicBoolean failDaily = new AtomicBoolean(false);
        volatile LeetCodeProfileVerificationResult.VerificationStatus verifyStatus =
                LeetCodeProfileVerificationResult.VerificationStatus.FOUND;

        FakeLeetCodeService() {
            super(null, null, new com.codepulse.core.config.IntegrationProperties(
                    new com.codepulse.core.config.IntegrationProperties.PlatformConfig(true, "https://lc.test", Duration.ofSeconds(1), Duration.ofSeconds(1), Duration.ofMinutes(5), 20, 0, Duration.ZERO, 2),
                    new com.codepulse.core.config.IntegrationProperties.PlatformConfig(true, "https://gfg.test", Duration.ofSeconds(1), Duration.ofSeconds(1), Duration.ofMinutes(5), 20, 0, Duration.ZERO, 2)
            ), java.time.Clock.systemUTC());
        }

        @Override
        public NormalizedDailyQuestion fetchDailyChallenge() {
            if (failDaily.get()) {
                throw new ExternalApiException("UPSTREAM_UNAVAILABLE", "LeetCode down", true, 503);
            }
            return new NormalizedDailyQuestion(
                    QuestionPlatform.LEETCODE, "1", "Two Sum", "two-sum",
                    QuestionDifficulty.EASY, "Easy", null, null, null, null, null,
                    "https://leetcode.com/problems/two-sum/",
                    LocalDate.now(ZoneId.of("UTC")), "UTC", ContentAvailability.METADATA_ONLY, List.of("Array")
            );
        }

        @Override
        public LeetCodeProfileVerificationResult verifyPublicProfile(String username) {
            boolean exists = verifyStatus == LeetCodeProfileVerificationResult.VerificationStatus.FOUND;
            return new LeetCodeProfileVerificationResult(username, verifyStatus, exists, "checked", Instant.now());
        }

        @Override
        public LeetCodeProfileStats fetchProfileStats(String username) {
            return new LeetCodeProfileStats(username, 50, 20, 25, 5, null, Map.of(), Map.of(), Instant.now(), "PUBLIC_STATS_AVAILABLE", false);
        }
    }

    static class FakeGfgService extends GeeksForGeeksService {
        FakeGfgService() {
            super(null, null, new com.codepulse.core.config.IntegrationProperties(
                    new com.codepulse.core.config.IntegrationProperties.PlatformConfig(true, "https://lc.test", Duration.ofSeconds(1), Duration.ofSeconds(1), Duration.ofMinutes(5), 20, 0, Duration.ZERO, 2),
                    new com.codepulse.core.config.IntegrationProperties.PlatformConfig(true, "https://gfg.test", Duration.ofSeconds(1), Duration.ofSeconds(1), Duration.ofMinutes(5), 20, 0, Duration.ZERO, 2)
            ), java.time.Clock.systemUTC());
        }

        @Override
        public NormalizedDailyQuestion fetchDailyQuestion() {
            return new NormalizedDailyQuestion(
                    QuestionPlatform.GEEKSFORGEEKS, null, "Kadane's Algorithm", null,
                    QuestionDifficulty.MEDIUM, "Medium", "<p>Summary</p>", null, null, "O(N)", "O(1)",
                    "https://www.geeksforgeeks.org/problems/kadanes-algorithm/1",
                    LocalDate.now(ZoneId.of("Asia/Kolkata")), "Asia/Kolkata", ContentAvailability.SUMMARY_AND_LINK, List.of()
            );
        }
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtEncoder jwtEncoder;

    @Autowired
    private DailyQuestionRepository questionRepo;

    @Autowired
    private DailyQuestionService dailyQuestionService;

    @Autowired
    private StudentProfileRepository studentRepo;

    @Autowired
    private FakeLeetCodeService fakeLeetCode;

    @BeforeEach
    void setUp() {
        questionRepo.deleteAll();
        studentRepo.deleteAll();
        fakeLeetCode.failDaily.set(false);
        fakeLeetCode.verifyStatus = LeetCodeProfileVerificationResult.VerificationStatus.FOUND;
    }

    @Test
    void handlesIndependentPlatformFailureAndIdempotentPersistence() throws Exception {
        String token = studentToken("stu-daily-1");
        fakeLeetCode.failDaily.set(true);

        mockMvc.perform(get("/api/questions/daily").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.leetcode.contentAvailability").value("UNAVAILABLE"))
                .andExpect(jsonPath("$.geeksforgeeks.title").value("Kadane's Algorithm"))
                .andExpect(jsonPath("$.geeksforgeeks.difficulty").value("MEDIUM"));

        // Repeated persistence for same platform/date must not create duplicates
        fakeLeetCode.failDaily.set(false);
        dailyQuestionService.persistIdempotently(fakeLeetCode.fetchDailyChallenge());
        dailyQuestionService.persistIdempotently(fakeLeetCode.fetchDailyChallenge());
        assertEquals(2, questionRepo.findAll().size());
    }

    @Test
    void verifiesStudentUsernameWithoutOverwritingOnUnavailableAndReturnsStats() throws Exception {
        String userId = "stu-verify-1";
        studentRepo.saveAndFlush(new StudentProfile(
                userId, "Alice", "alice@example.com", "alice_lc", true, false, false, true, Instant.now()
        ));
        String token = studentToken(userId);

        mockMvc.perform(post("/api/student/leetcode/verify").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("FOUND"))
                .andExpect(jsonPath("$.publicProfileExists").value(true));

        // Upstream UNAVAILABLE must NOT overwrite FOUND state
        fakeLeetCode.verifyStatus = LeetCodeProfileVerificationResult.VerificationStatus.UNAVAILABLE;
        mockMvc.perform(post("/api/student/leetcode/verify").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UNAVAILABLE"));

        StudentProfile reloaded = studentRepo.findByUserId(userId).orElseThrow();
        assertEquals("FOUND", reloaded.getLeetcodeVerificationStatus());

        mockMvc.perform(get("/api/student/leetcode/stats").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalSolved").value(50));

        // Unauthenticated requests blocked
        mockMvc.perform(get("/api/questions/daily")).andExpect(status().isUnauthorized());
    }

    private String studentToken(String userId) {
        Instant now = Instant.now();
        return TestRsaJwtConfig.mintToken(jwtEncoder, userId, "STUDENT",
                "codepulse-auth", "codepulse-api", now, now.plus(Duration.ofMinutes(15)));
    }
}
