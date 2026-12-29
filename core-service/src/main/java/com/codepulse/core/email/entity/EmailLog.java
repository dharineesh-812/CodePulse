package com.codepulse.core.email.entity;

import com.codepulse.core.integration.common.QuestionPlatform;
import com.codepulse.core.question.entity.DailyQuestion;
import com.codepulse.core.student.StudentProfile;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(
        name = "email_logs",
        uniqueConstraints = @UniqueConstraint(name = "ux_email_logs_student_question", columnNames = {"student_id", "question_id"})
)
public class EmailLog {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "student_id", nullable = false, updatable = false)
    private StudentProfile student;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "question_id", nullable = false, updatable = false)
    private DailyQuestion question;

    @Enumerated(EnumType.STRING)
    @Column(name = "platform", length = 20, nullable = false)
    private QuestionPlatform platform;

    @Enumerated(EnumType.STRING)
    @Column(name = "delivery_status", length = 20, nullable = false)
    private EmailDeliveryStatus deliveryStatus;

    @Column(name = "retry_count", nullable = false)
    private int retryCount;

    @Column(name = "attempt_count", nullable = false)
    private int attemptCount;

    @Column(name = "next_retry_at")
    private Instant nextRetryAt;

    @Column(name = "processing_started_at")
    private Instant processingStartedAt;

    @Column(name = "sent_at")
    private Instant sentAt;

    @Column(name = "last_attempt_at")
    private Instant lastAttemptAt;

    @Column(name = "last_error_code", length = 60)
    private String lastErrorCode;

    @Column(name = "error_message", columnDefinition = "TEXT")
    private String errorMessage;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected EmailLog() {
    }

    public EmailLog(StudentProfile student, DailyQuestion question, Instant now) {
        this.id = UUID.randomUUID();
        this.student = student;
        this.question = question;
        this.platform = question.getPlatform();
        this.deliveryStatus = EmailDeliveryStatus.PENDING;
        this.retryCount = 0;
        this.attemptCount = 0;
        this.createdAt = now;
        this.updatedAt = now;
    }

    public UUID getId() { return id; }
    public StudentProfile getStudent() { return student; }
    public DailyQuestion getQuestion() { return question; }
    public QuestionPlatform getPlatform() { return platform; }
    public EmailDeliveryStatus getDeliveryStatus() { return deliveryStatus; }
    public int getRetryCount() { return retryCount; }
    public int getAttemptCount() { return attemptCount; }
    public Instant getNextRetryAt() { return nextRetryAt; }
    public Instant getProcessingStartedAt() { return processingStartedAt; }
    public Instant getSentAt() { return sentAt; }
    public Instant getLastAttemptAt() { return lastAttemptAt; }
    public String getLastErrorCode() { return lastErrorCode; }
    public String getErrorMessage() { return errorMessage; }

    public void markProcessing(Instant now) {
        this.deliveryStatus = EmailDeliveryStatus.PROCESSING;
        this.processingStartedAt = now;
        this.lastAttemptAt = now;
        this.attemptCount += 1;
        this.retryCount = Math.max(0, this.attemptCount - 1);
        this.nextRetryAt = null;
        this.updatedAt = now;
    }

    public void markSent(Instant now) {
        this.deliveryStatus = EmailDeliveryStatus.SENT;
        this.sentAt = now;
        this.nextRetryAt = null;
        this.lastErrorCode = null;
        this.errorMessage = null;
        this.updatedAt = now;
    }

    public void markFailed(String errorCode, String message, Instant nextRetryAt, Instant now) {
        this.deliveryStatus = EmailDeliveryStatus.FAILED;
        this.lastErrorCode = errorCode;
        this.errorMessage = truncate(message, 500);
        this.nextRetryAt = nextRetryAt;
        this.updatedAt = now;
    }

    public void markSkipped(String errorCode, String reason, Instant now) {
        this.deliveryStatus = EmailDeliveryStatus.SKIPPED;
        this.lastErrorCode = errorCode;
        this.errorMessage = truncate(reason, 500);
        this.nextRetryAt = null;
        this.updatedAt = now;
    }

    public void markUnknown(String errorCode, String reason, Instant now) {
        this.deliveryStatus = EmailDeliveryStatus.UNKNOWN;
        this.lastErrorCode = errorCode;
        this.errorMessage = truncate(reason, 500);
        this.nextRetryAt = null;
        this.updatedAt = now;
    }

    private String truncate(String s, int max) {
        if (s == null) return null;
        return s.length() <= max ? s : s.substring(0, max);
    }
}
