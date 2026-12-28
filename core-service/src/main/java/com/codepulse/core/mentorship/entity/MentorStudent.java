package com.codepulse.core.mentorship.entity;

import com.codepulse.core.mentorship.exception.MentorshipException;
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
import jakarta.persistence.Version;
import org.springframework.http.HttpStatus;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "mentor_students")
public class MentorStudent {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "student_id", nullable = false, updatable = false)
    private StudentProfile student;

    @Column(name = "mentor_user_id", length = 36, nullable = false, updatable = false)
    private String mentorUserId;

    @Column(name = "mentor_name", length = 120, nullable = false)
    private String mentorName;

    @Column(name = "mentor_email", length = 255, nullable = false)
    private String mentorEmail;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", length = 20, nullable = false)
    private MentorshipStatus status;

    @Column(name = "requested_at", nullable = false, updatable = false)
    private Instant requestedAt;

    @Column(name = "responded_at")
    private Instant respondedAt;

    @Column(name = "ended_at")
    private Instant endedAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Version
    @Column(name = "version", nullable = false)
    private Long version;

    protected MentorStudent() {
    }

    public MentorStudent(
            StudentProfile student,
            String mentorUserId,
            String mentorName,
            String mentorEmail,
            Instant now
    ) {
        this.id = UUID.randomUUID();
        this.student = student;
        this.mentorUserId = mentorUserId;
        this.mentorName = mentorName;
        this.mentorEmail = mentorEmail;
        this.status = MentorshipStatus.PENDING;
        this.requestedAt = now;
        this.updatedAt = now;
    }

    public UUID getId() {
        return id;
    }

    public StudentProfile getStudent() {
        return student;
    }

    public String getMentorUserId() {
        return mentorUserId;
    }

    public String getMentorName() {
        return mentorName;
    }

    public String getMentorEmail() {
        return mentorEmail;
    }

    public MentorshipStatus getStatus() {
        return status;
    }

    public Instant getRequestedAt() {
        return requestedAt;
    }

    public Instant getRespondedAt() {
        return respondedAt;
    }

    public Instant getEndedAt() {
        return endedAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public Long getVersion() {
        return version;
    }

    public void accept(Instant now) {
        requireStatus(MentorshipStatus.PENDING, "Only pending requests can be accepted");
        this.status = MentorshipStatus.ACCEPTED;
        this.respondedAt = now;
        this.updatedAt = now;
    }

    public void reject(Instant now) {
        requireStatus(MentorshipStatus.PENDING, "Only pending requests can be rejected");
        this.status = MentorshipStatus.REJECTED;
        this.respondedAt = now;
        this.updatedAt = now;
    }

    public void cancel(Instant now) {
        requireStatus(MentorshipStatus.PENDING, "Only pending requests can be cancelled");
        this.status = MentorshipStatus.CANCELLED;
        this.endedAt = now;
        this.updatedAt = now;
    }

    public void revoke(Instant now) {
        requireStatus(MentorshipStatus.ACCEPTED, "Only active mentorships can be revoked");
        this.status = MentorshipStatus.REVOKED;
        this.endedAt = now;
        this.updatedAt = now;
    }

    private void requireStatus(MentorshipStatus expected, String message) {
        if (this.status != expected) {
            throw new MentorshipException(
                    HttpStatus.CONFLICT,
                    "INVALID_MENTORSHIP_TRANSITION",
                    message
            );
        }
    }
}
