package com.codepulse.core.email.entity;

import com.codepulse.core.integration.common.QuestionPlatform;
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

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "unsubscribe_tokens")
public class UnsubscribeToken {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "student_id", nullable = false, updatable = false)
    private StudentProfile student;

    @Enumerated(EnumType.STRING)
    @Column(name = "platform", length = 20, nullable = false)
    private QuestionPlatform platform;

    @Column(name = "token_hash", length = 64, nullable = false, unique = true)
    private String tokenHash;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "used_at")
    private Instant usedAt;

    protected UnsubscribeToken() {
    }

    public UnsubscribeToken(StudentProfile student, QuestionPlatform platform, String tokenHash, Instant now) {
        this.id = UUID.randomUUID();
        this.student = student;
        this.platform = platform;
        this.tokenHash = tokenHash;
        this.createdAt = now;
    }

    public UUID getId() { return id; }
    public StudentProfile getStudent() { return student; }
    public QuestionPlatform getPlatform() { return platform; }
    public String getTokenHash() { return tokenHash; }
    public Instant getUsedAt() { return usedAt; }

    public void markUsed(Instant now) {
        if (this.usedAt == null) {
            this.usedAt = now;
        }
    }
}
