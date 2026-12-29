package com.codepulse.core.email;

import com.codepulse.core.TestRsaJwtConfig;
import com.codepulse.core.email.entity.EmailDeliveryStatus;
import com.codepulse.core.email.entity.EmailLog;
import com.codepulse.core.email.repository.EmailLogRepository;
import com.codepulse.core.email.repository.UnsubscribeTokenRepository;
import com.codepulse.core.email.service.DailyEmailDeliveryService;
import com.codepulse.core.email.service.EmailTemplateRenderer;
import com.codepulse.core.email.service.UnsubscribeService;
import com.codepulse.core.integration.auth.AuthServiceClient;
import com.codepulse.core.integration.auth.AuthUserIdentity;
import com.codepulse.core.integration.common.ContentAvailability;
import com.codepulse.core.integration.common.QuestionDifficulty;
import com.codepulse.core.integration.common.QuestionPlatform;
import com.codepulse.core.question.entity.DailyQuestion;
import com.codepulse.core.question.repository.DailyQuestionRepository;
import com.codepulse.core.student.StudentProfile;
import com.codepulse.core.student.StudentProfileRepository;
import jakarta.mail.internet.MimeMessage;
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
import org.springframework.mail.MailException;
import org.springframework.mail.MailSendException;
import org.springframework.mail.javamail.JavaMailSenderImpl;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.client.RestClient;

import java.net.SocketTimeoutException;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import({TestRsaJwtConfig.class, EmailAutomationIntegrationTest.MailAndAuthTestConfig.class})
class EmailAutomationIntegrationTest {

    @TestConfiguration
    static class MailAndAuthTestConfig {
        @Bean
        @Primary
        public RecordingMailSender recordingMailSender() {
            return new RecordingMailSender();
        }

        @Bean
        @Primary
        public StubAuthClient stubAuthClient() {
            return new StubAuthClient();
        }
    }

    static class RecordingMailSender extends JavaMailSenderImpl {
        final List<MimeMessage> sent = new CopyOnWriteArrayList<>();
        final AtomicReference<RuntimeException> failNext = new AtomicReference<>();

        @Override
        public void send(MimeMessage mimeMessage) throws MailException {
            RuntimeException ex = failNext.getAndSet(null);
            if (ex != null) {
                throw ex;
            }
            sent.add(mimeMessage);
        }

        void reset() {
            sent.clear();
            failNext.set(null);
        }
    }

    static class StubAuthClient extends AuthServiceClient {
        final Map<String, AuthUserIdentity> users = new ConcurrentHashMap<>();

        StubAuthClient() {
            super(RestClient.create(), null);
        }

        @Override
        public Optional<AuthUserIdentity> getUserById(String userId) {
            return Optional.ofNullable(users.get(userId));
        }

        void reset() {
            users.clear();
        }
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private DailyEmailDeliveryService deliveryService;

    @Autowired
    private EmailTemplateRenderer renderer;

    @Autowired
    private UnsubscribeService unsubscribeService;

    @Autowired
    private EmailLogRepository emailLogRepo;

    @Autowired
    private UnsubscribeTokenRepository tokenRepo;

    @Autowired
    private DailyQuestionRepository questionRepo;

    @Autowired
    private StudentProfileRepository studentRepo;

    @Autowired
    private RecordingMailSender mailSender;

    @Autowired
    private StubAuthClient authClient;

    private LocalDate today;
    private DailyQuestion lcQuestion;
    private DailyQuestion gfgQuestion;

    @BeforeEach
    void setUp() {
        emailLogRepo.deleteAll();
        tokenRepo.deleteAll();
        questionRepo.deleteAll();
        studentRepo.deleteAll();
        mailSender.reset();
        authClient.reset();

        today = LocalDate.of(2026, 12, 29);
        lcQuestion = questionRepo.saveAndFlush(new DailyQuestion(
                QuestionPlatform.LEETCODE, "1", "Two Sum", "two-sum",
                QuestionDifficulty.EASY, "Easy",
                "<p>Summary text</p><script>alert(1)</script>",
                "Input: nums = [2,7,11,15], target = 9\nOutput: [0,1]",
                "2 <= nums.length <= 10^4",
                null, null,
                ContentAvailability.SUMMARY_AND_LINK,
                "https://leetcode.com/problems/two-sum/",
                today, "UTC", Instant.now()
        ));
        gfgQuestion = questionRepo.saveAndFlush(new DailyQuestion(
                QuestionPlatform.GEEKSFORGEEKS, null, "Kadane's Algorithm", null,
                QuestionDifficulty.MEDIUM, "Medium",
                "<p>Find maximum subarray sum.</p>",
                "Input: arr = [2, 3, -8, 7]\nOutput: 7",
                "1 <= arr.length <= 10^5",
                "O(N)", "O(1)",
                ContentAvailability.SUMMARY_AND_LINK,
                "https://www.geeksforgeeks.org/problems/kadanes-algorithm/1",
                today, "Asia/Kolkata", Instant.now()
        ));
    }

    @Test
    void rendersSeparateSanitizedHtmlAndPlainTextTemplates() {
        EmailTemplateRenderer.RenderedEmail lc = renderer.render(lcQuestion, "http://localhost:5173/unsubscribe?token=abc");
        assertEquals("CodePulse | LeetCode Daily Challenge | 2026-12-29", lc.subject());
        assertTrue(lc.htmlBody().contains("Two Sum"));
        assertTrue(lc.htmlBody().contains("https://leetcode.com/problems/two-sum/"));
        assertTrue(lc.htmlBody().contains("http://localhost:5173/unsubscribe?token=abc"));
        assertFalse(lc.htmlBody().contains("<script"));
        assertFalse(lc.htmlBody().contains("Kadane"));
        assertTrue(lc.textBody().contains("Solve Problem: https://leetcode.com/problems/two-sum/"));

        EmailTemplateRenderer.RenderedEmail gfg = renderer.render(gfgQuestion, "http://localhost:5173/unsubscribe?token=xyz");
        assertEquals("CodePulse | GFG Problem of the Day | 2026-12-29", gfg.subject());
        assertTrue(gfg.htmlBody().contains("Kadane"));
        assertTrue(gfg.htmlBody().contains("O(N)"));
        assertFalse(gfg.htmlBody().contains("Two Sum"));
    }

    @Test
    void deliversSeparateEmailsEnforcesEligibilityAndDeduplicates() throws Exception {
        StudentProfile eligible = studentRepo.saveAndFlush(new StudentProfile(
                "u-elig", "Eligible", "elig@example.com", "elig_lc", true, true, true, true, Instant.now()
        ));
        StudentProfile gfgOnly = studentRepo.saveAndFlush(new StudentProfile(
                "u-gfg", "GFG Only", "gfg@example.com", "gfg_lc", true, false, true, true, Instant.now()
        ));
        studentRepo.saveAndFlush(new StudentProfile(
                "u-unver", "Unverified", "unver@example.com", "unv_lc", false, true, true, true, Instant.now()
        ));
        studentRepo.saveAndFlush(new StudentProfile(
                "u-dis", "Disabled", "dis@example.com", "dis_lc", true, true, true, true, Instant.now()
        ));

        authClient.users.put("u-elig", new AuthUserIdentity("u-elig", "Eligible", "elig@example.com", "STUDENT", true, "ACTIVE"));
        authClient.users.put("u-gfg", new AuthUserIdentity("u-gfg", "GFG Only", "gfg@example.com", "STUDENT", true, "ACTIVE"));
        authClient.users.put("u-unver", new AuthUserIdentity("u-unver", "Unverified", "unver@example.com", "STUDENT", false, "PENDING_VERIFICATION"));
        authClient.users.put("u-dis", new AuthUserIdentity("u-dis", "Disabled", "dis@example.com", "STUDENT", true, "DISABLED"));

        DailyEmailDeliveryService.BatchSummary lcSummary = deliveryService.deliverForPlatform(QuestionPlatform.LEETCODE, today);
        assertEquals(1, lcSummary.sent());
        assertEquals(1, mailSender.sent.size());
        assertTrue(mailSender.sent.get(0).getHeader("List-Unsubscribe") != null);

        // Repeat delivery must deduplicate
        DailyEmailDeliveryService.BatchSummary lcRepeat = deliveryService.deliverForPlatform(QuestionPlatform.LEETCODE, today);
        assertEquals(0, lcRepeat.sent());
        assertEquals(1, mailSender.sent.size());

        // GFG delivers independently to both eligible and gfgOnly
        DailyEmailDeliveryService.BatchSummary gfgSummary = deliveryService.deliverForPlatform(QuestionPlatform.GEEKSFORGEEKS, today);
        assertEquals(2, gfgSummary.sent());
        assertEquals(3, mailSender.sent.size());

        // Wrong date returns 0 sent
        DailyEmailDeliveryService.BatchSummary wrongDate = deliveryService.deliverForPlatform(QuestionPlatform.LEETCODE, today.plusDays(1));
        assertEquals(0, wrongDate.sent());

        assertEquals(EmailDeliveryStatus.SENT,
                emailLogRepo.findByStudent_IdAndQuestion_Id(eligible.getId(), lcQuestion.getId()).orElseThrow().getDeliveryStatus());
        assertEquals(EmailDeliveryStatus.SENT,
                emailLogRepo.findByStudent_IdAndQuestion_Id(gfgOnly.getId(), gfgQuestion.getId()).orElseThrow().getDeliveryStatus());
    }

    @Test
    void classifiesTransientPermanentAndAmbiguousSmtpFailures() {
        StudentProfile s1 = studentRepo.saveAndFlush(new StudentProfile(
                "u-f1", "Fail1", "f1@example.com", "f1_lc", true, true, false, true, Instant.now()
        ));
        authClient.users.put("u-f1", new AuthUserIdentity("u-f1", "Fail1", "f1@example.com", "STUDENT", true, "ACTIVE"));

        // Transient failure -> FAILED, then retry succeeds -> SENT
        mailSender.failNext.set(new MailSendException("Temporary error"));
        assertEquals(EmailDeliveryStatus.FAILED, deliveryService.deliverSingleStudent(s1.getId(), lcQuestion));
        DailyEmailDeliveryService.BatchSummary retried = deliveryService.retryEligibleFailures();
        assertEquals(1, retried.sent());

        // Permanent failure -> SKIPPED
        StudentProfile s2 = studentRepo.saveAndFlush(new StudentProfile(
                "u-f2", "Fail2", "f2@example.com", "f2_lc", true, true, false, true, Instant.now()
        ));
        authClient.users.put("u-f2", new AuthUserIdentity("u-f2", "Fail2", "f2@example.com", "STUDENT", true, "ACTIVE"));
        mailSender.failNext.set(new MailSendException("550 Recipient address rejected"));
        assertEquals(EmailDeliveryStatus.SKIPPED, deliveryService.deliverSingleStudent(s2.getId(), lcQuestion));

        // Ambiguous timeout -> UNKNOWN (not retried)
        StudentProfile s3 = studentRepo.saveAndFlush(new StudentProfile(
                "u-f3", "Fail3", "f3@example.com", "f3_lc", true, true, false, true, Instant.now()
        ));
        authClient.users.put("u-f3", new AuthUserIdentity("u-f3", "Fail3", "f3@example.com", "STUDENT", true, "ACTIVE"));
        mailSender.failNext.set(new MailSendException("timeout", new SocketTimeoutException("read timed out")));
        assertEquals(EmailDeliveryStatus.UNKNOWN, deliveryService.deliverSingleStudent(s3.getId(), lcQuestion));
        EmailLog log3 = emailLogRepo.findByStudent_IdAndQuestion_Id(s3.getId(), lcQuestion.getId()).orElseThrow();
        assertEquals(EmailDeliveryStatus.UNKNOWN, log3.getDeliveryStatus());
    }

    @Test
    void unsubscribeConfirmsPlatformSpecificallyAndProtectsAgainstGetScanners() throws Exception {
        StudentProfile student = studentRepo.saveAndFlush(new StudentProfile(
                "u-unsub", "Unsub", "unsub@example.com", "unsub_lc", true, true, true, true, Instant.now()
        ));
        String url = unsubscribeService.issueUnsubscribeUrl(student, QuestionPlatform.LEETCODE);
        String token = url.substring(url.indexOf("token=") + 6);

        // GET does NOT mutate subscription state
        mockMvc.perform(get("/api/subscriptions/unsubscribe").param("token", token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.platform").value("LEETCODE"))
                .andExpect(jsonPath("$.alreadyUnsubscribed").value(false));
        assertTrue(studentRepo.findById(student.getId()).orElseThrow().isLeetcodeEmailEnabled());

        // POST confirms unsubscribe for LEETCODE only
        mockMvc.perform(post("/api/subscriptions/unsubscribe")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"token\":\"" + token + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.platform").value("LEETCODE"))
                .andExpect(jsonPath("$.alreadyUnsubscribed").value(true));

        StudentProfile reloaded = studentRepo.findById(student.getId()).orElseThrow();
        assertFalse(reloaded.isLeetcodeEmailEnabled());
        assertTrue(reloaded.isGfgEmailEnabled());

        // Invalid token returns 400
        mockMvc.perform(get("/api/subscriptions/unsubscribe").param("token", "bogus"))
                .andExpect(status().isBadRequest());
    }
}
