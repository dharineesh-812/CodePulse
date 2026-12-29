package com.codepulse.core.email.service;

import com.codepulse.core.config.EmailProperties;
import com.codepulse.core.email.entity.EmailDeliveryStatus;
import com.codepulse.core.email.entity.EmailLog;
import com.codepulse.core.email.repository.EmailLogRepository;
import com.codepulse.core.integration.auth.AuthServiceClient;
import com.codepulse.core.integration.auth.AuthUserIdentity;
import com.codepulse.core.integration.common.QuestionPlatform;
import com.codepulse.core.question.entity.DailyQuestion;
import com.codepulse.core.question.repository.DailyQuestionRepository;
import com.codepulse.core.student.StudentProfile;
import com.codepulse.core.student.StudentProfileRepository;
import jakarta.annotation.PreDestroy;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.AddressException;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.mail.MailAuthenticationException;
import org.springframework.mail.MailParseException;
import org.springframework.mail.MailSendException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.io.UnsupportedEncodingException;
import java.net.SocketTimeoutException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

/**
 * Coordinates separate daily challenge email delivery per platform.
 *
 * Guarantees & caveats:
 * - Never holds a database transaction open during SMTP network calls.
 * - Uses UNIQUE(student_id, question_id) plus pessimistic claim (PENDING/FAILED -> PROCESSING)
 *   to prevent duplicate concurrent delivery processing.
 * - Does NOT claim exactly-once delivery over SMTP: if SMTP accepts a message and the subsequent
 *   database update fails, a duplicate may occur. Ambiguous timeout outcomes are marked UNKNOWN
 *   rather than blindly retried.
 */
@Service
public class DailyEmailDeliveryService {

    public record BatchSummary(int sent, int skipped, int failed, int unknown) {
    }

    private static final Logger log = LoggerFactory.getLogger(DailyEmailDeliveryService.class);

    private final EmailLogRepository emailLogRepository;
    private final DailyQuestionRepository questionRepository;
    private final StudentProfileRepository studentRepository;
    private final AuthServiceClient authServiceClient;
    private final EmailTemplateRenderer renderer;
    private final UnsubscribeService unsubscribeService;
    private final JavaMailSender mailSender;
    private final EmailProperties emailProperties;
    private final TransactionTemplate transactionTemplate;
    private final Clock clock;
    private final ExecutorService workerPool;

    public DailyEmailDeliveryService(
            EmailLogRepository emailLogRepository,
            DailyQuestionRepository questionRepository,
            StudentProfileRepository studentRepository,
            AuthServiceClient authServiceClient,
            EmailTemplateRenderer renderer,
            UnsubscribeService unsubscribeService,
            JavaMailSender mailSender,
            EmailProperties emailProperties,
            TransactionTemplate transactionTemplate,
            Clock clock
    ) {
        this.emailLogRepository = emailLogRepository;
        this.questionRepository = questionRepository;
        this.studentRepository = studentRepository;
        this.authServiceClient = authServiceClient;
        this.renderer = renderer;
        this.unsubscribeService = unsubscribeService;
        this.mailSender = mailSender;
        this.emailProperties = emailProperties;
        this.transactionTemplate = transactionTemplate;
        this.clock = clock;
        this.workerPool = Executors.newFixedThreadPool(emailProperties.effectiveWorkerPoolSize());
    }

    @PreDestroy
    public void shutdown() {
        workerPool.shutdown();
    }

    public BatchSummary deliverForPlatform(QuestionPlatform platform, LocalDate targetDate) {
        if (!emailProperties.dailyEmailEnabled()) {
            log.info("Daily email delivery disabled; skipping {} batch for {}", platform, targetDate);
            return new BatchSummary(0, 0, 0, 0);
        }

        Optional<DailyQuestion> questionOpt = questionRepository.findByPlatformAndQuestionDate(platform, targetDate);
        if (questionOpt.isEmpty()) {
            log.warn("No {} question found for date {}; skipping delivery batch", platform, targetDate);
            return new BatchSummary(0, 0, 0, 0);
        }

        DailyQuestion question = questionOpt.get();
        if (!question.getQuestionDate().equals(targetDate)) {
            log.warn("Question date mismatch for {} (expected {}, got {}); refusing to send stale question",
                    platform, targetDate, question.getQuestionDate());
            return new BatchSummary(0, 0, 0, 0);
        }

        List<StudentProfile> students = studentRepository.findAll();
        int sent = 0, skipped = 0, failed = 0, unknown = 0;

        List<Future<EmailDeliveryStatus>> futures = students.stream()
                .map(s -> workerPool.submit(() -> deliverSingleStudent(s.getId(), question)))
                .toList();

        for (Future<EmailDeliveryStatus> future : futures) {
            try {
                EmailDeliveryStatus outcome = future.get();
                switch (outcome) {
                    case SENT -> sent++;
                    case FAILED -> failed++;
                    case UNKNOWN -> unknown++;
                    default -> skipped++;
                }
            } catch (Exception ex) {
                log.warn("Worker error during {} email delivery batch", platform);
                failed++;
            }
        }

        log.info("Completed {} email batch for {}: sent={}, skipped={}, failed={}, unknown={}",
                platform, targetDate, sent, skipped, failed, unknown);
        return new BatchSummary(sent, skipped, failed, unknown);
    }

    public BatchSummary retryEligibleFailures() {
        if (!emailProperties.dailyEmailEnabled()) {
            return new BatchSummary(0, 0, 0, 0);
        }
        Instant now = Instant.now(clock);
        List<EmailLog> eligible = emailLogRepository.findEligibleRetries(
                EmailDeliveryStatus.FAILED,
                now,
                emailProperties.effectiveMaxAttempts()
        );
        int sent = 0, skipped = 0, failed = 0, unknown = 0;
        for (EmailLog entry : eligible) {
            EmailDeliveryStatus status = deliverSingleStudent(entry.getStudent().getId(), entry.getQuestion());
            switch (status) {
                case SENT -> sent++;
                case FAILED -> failed++;
                case UNKNOWN -> unknown++;
                default -> skipped++;
            }
        }
        return new BatchSummary(sent, skipped, failed, unknown);
    }

    public EmailDeliveryStatus deliverSingleStudent(UUID studentProfileId, DailyQuestion question) {
        // 1. Re-read live student profile and subscription state right before sending.
        StudentProfile student = studentRepository.findById(studentProfileId).orElse(null);
        if (student == null || !isSubscribed(student, question.getPlatform())) {
            return EmailDeliveryStatus.SKIPPED;
        }

        // 2. Verify live account eligibility via auth-service internal API.
        AuthUserIdentity identity;
        try {
            identity = authServiceClient.getUserById(student.getUserId()).orElse(null);
        } catch (Exception ex) {
            log.warn("Auth eligibility check failed for student profile {}; deferring delivery", studentProfileId);
            return EmailDeliveryStatus.SKIPPED;
        }
        if (identity == null
                || !"STUDENT".equals(identity.role())
                || !identity.emailVerified()
                || !"ACTIVE".equals(identity.accountStatus())) {
            return EmailDeliveryStatus.SKIPPED;
        }

        // 3. Short atomic DB transaction to claim PENDING/FAILED -> PROCESSING (no SMTP inside tx!).
        ClaimedLog claimed = claimForProcessing(student, question);
        if (claimed == null) {
            return EmailDeliveryStatus.SKIPPED;
        }

        // 4. Send email outside any open DB transaction.
        try {
            String unsubscribeUrl = unsubscribeService.issueUnsubscribeUrl(student, question.getPlatform());
            EmailTemplateRenderer.RenderedEmail rendered = renderer.render(question, unsubscribeUrl);
            sendMimeMessage(identity.email(), rendered, unsubscribeUrl);
            markSent(claimed.logId());
            return EmailDeliveryStatus.SENT;
        } catch (Exception ex) {
            return classifyAndRecordFailure(claimed.logId(), claimed.attemptCount(), ex);
        }
    }

    private record ClaimedLog(UUID logId, int attemptCount) {
    }

    private ClaimedLog claimForProcessing(StudentProfile student, DailyQuestion question) {
        Instant now = Instant.now(clock);
        try {
            return transactionTemplate.execute(status -> {
                Optional<EmailLog> existingOpt = emailLogRepository.findForUpdateByStudentAndQuestion(
                        student.getId(), question.getId()
                );
                EmailLog entry;
                if (existingOpt.isPresent()) {
                    entry = existingOpt.get();
                    if (entry.getDeliveryStatus() == EmailDeliveryStatus.SENT
                            || entry.getDeliveryStatus() == EmailDeliveryStatus.PROCESSING
                            || entry.getDeliveryStatus() == EmailDeliveryStatus.SKIPPED
                            || entry.getDeliveryStatus() == EmailDeliveryStatus.UNKNOWN) {
                        return null;
                    }
                    if (entry.getAttemptCount() >= emailProperties.effectiveMaxAttempts()) {
                        return null;
                    }
                } else {
                    entry = new EmailLog(student, question, now);
                }
                entry.markProcessing(now);
                EmailLog saved = emailLogRepository.saveAndFlush(entry);
                return new ClaimedLog(saved.getId(), saved.getAttemptCount());
            });
        } catch (DataIntegrityViolationException ex) {
            // Concurrent worker already claimed this (student_id, question_id) pair.
            return null;
        }
    }

    private void sendMimeMessage(String recipientEmail, EmailTemplateRenderer.RenderedEmail rendered, String unsubscribeUrl)
            throws MessagingException, UnsupportedEncodingException {
        MimeMessage message = mailSender.createMimeMessage();
        MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
        helper.setFrom(new InternetAddress(emailProperties.effectiveFromEmail(), emailProperties.effectiveFromName()));
        helper.setTo(recipientEmail);
        helper.setSubject(rendered.subject());
        helper.setText(rendered.textBody(), rendered.htmlBody());
        message.addHeader("List-Unsubscribe", "<" + unsubscribeUrl + ">");
        message.addHeader("List-Unsubscribe-Post", "List-Unsubscribe=One-Click");
        mailSender.send(message);
    }

    private void markSent(UUID logId) {
        Instant now = Instant.now(clock);
        transactionTemplate.executeWithoutResult(status ->
                emailLogRepository.findById(logId).ifPresent(entry -> {
                    entry.markSent(now);
                    emailLogRepository.save(entry);
                })
        );
    }

    private EmailDeliveryStatus classifyAndRecordFailure(UUID logId, int attemptCount, Exception ex) {
        Instant now = Instant.now(clock);
        if (isAmbiguousTimeout(ex)) {
            transactionTemplate.executeWithoutResult(status ->
                    emailLogRepository.findById(logId).ifPresent(entry -> {
                        entry.markUnknown("AMBIGUOUS_SMTP_TIMEOUT", "SMTP timed out; delivery outcome unknown", now);
                        emailLogRepository.save(entry);
                    })
            );
            return EmailDeliveryStatus.UNKNOWN;
        }

        if (isPermanentFailure(ex)) {
            transactionTemplate.executeWithoutResult(status ->
                    emailLogRepository.findById(logId).ifPresent(entry -> {
                        entry.markSkipped("PERMANENT_SMTP_FAILURE", "Recipient rejected or invalid address", now);
                        emailLogRepository.save(entry);
                    })
            );
            return EmailDeliveryStatus.SKIPPED;
        }

        Instant nextRetry = attemptCount >= emailProperties.effectiveMaxAttempts()
                ? null
                : now.plus(backoffForAttempt(attemptCount));
        transactionTemplate.executeWithoutResult(status ->
                emailLogRepository.findById(logId).ifPresent(entry -> {
                    entry.markFailed("TRANSIENT_SMTP_FAILURE", "Temporary delivery failure", nextRetry, now);
                    emailLogRepository.save(entry);
                })
        );
        return EmailDeliveryStatus.FAILED;
    }

    private boolean isSubscribed(StudentProfile s, QuestionPlatform platform) {
        return platform == QuestionPlatform.LEETCODE
                ? s.isLeetcodeEmailEnabled()
                : s.isGfgEmailEnabled();
    }

    private boolean isAmbiguousTimeout(Throwable ex) {
        Throwable cursor = ex;
        while (cursor != null) {
            if (cursor instanceof SocketTimeoutException) {
                return true;
            }
            cursor = cursor.getCause();
        }
        return false;
    }

    private boolean isPermanentFailure(Exception ex) {
        if (ex instanceof AddressException || ex instanceof MailParseException || ex instanceof MailAuthenticationException) {
            return true;
        }
        if (ex instanceof MailSendException && ex.getMessage() != null) {
            String msg = ex.getMessage();
            return msg.contains("550") || msg.contains("551") || msg.contains("553") || msg.contains("Invalid address");
        }
        return false;
    }

    private Duration backoffForAttempt(int attemptCount) {
        long multiplier = 1L << Math.min(4, Math.max(0, attemptCount - 1));
        return emailProperties.effectiveRetryBackoff().multipliedBy(multiplier);
    }
}
