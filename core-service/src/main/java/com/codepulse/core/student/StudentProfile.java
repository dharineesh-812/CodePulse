package com.codepulse.core.student;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "student_profiles")
public class StudentProfile {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "user_id", length = 36, nullable = false, unique = true, updatable = false)
    private String userId;

    @Column(name = "student_name", length = 120)
    private String studentName;

    @Column(name = "student_email", length = 255)
    private String studentEmail;

    @Column(name = "leetcode_username", length = 100, nullable = false)
    private String leetcodeUsername;

    @Column(name = "leetcode_username_verified", nullable = false)
    private boolean leetcodeUsernameVerified;

    @Column(name = "leetcode_verification_status", length = 30, nullable = false)
    private String leetcodeVerificationStatus;

    @Column(name = "leetcode_verified_at")
    private Instant leetcodeVerifiedAt;

    @Column(name = "email_verified", nullable = false)
    private boolean emailVerified;

    @Column(name = "leetcode_email_enabled", nullable = false)
    private boolean leetcodeEmailEnabled;

    @Column(name = "gfg_email_enabled", nullable = false)
    private boolean gfgEmailEnabled;

    @Column(name = "onboarding_completed", nullable = false)
    private boolean onboardingCompleted;

    @Column(name = "last_synced_at")
    private Instant lastSyncedAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected StudentProfile() {
    }

    public StudentProfile(
            String userId,
            String studentName,
            String studentEmail,
            String leetcodeUsername,
            boolean emailVerified,
            boolean leetcodeEmailEnabled,
            boolean gfgEmailEnabled,
            boolean onboardingCompleted,
            Instant now
    ) {
        this.id = UUID.randomUUID();
        this.userId = userId;
        this.studentName = studentName;
        this.studentEmail = studentEmail;
        this.leetcodeUsername = leetcodeUsername;
        this.leetcodeUsernameVerified = false;
        this.leetcodeVerificationStatus = "UNVERIFIED";
        this.leetcodeVerifiedAt = null;
        this.emailVerified = emailVerified;
        this.leetcodeEmailEnabled = leetcodeEmailEnabled;
        this.gfgEmailEnabled = gfgEmailEnabled;
        this.onboardingCompleted = onboardingCompleted;
        this.createdAt = now;
        this.updatedAt = now;
    }

    public UUID getId() {
        return id;
    }

    public String getUserId() {
        return userId;
    }

    public String getStudentName() {
        return studentName;
    }

    public String getStudentEmail() {
        return studentEmail;
    }

    public String getLeetcodeUsername() {
        return leetcodeUsername;
    }

    public boolean isLeetcodeUsernameVerified() {
        return leetcodeUsernameVerified;
    }

    public String getLeetcodeVerificationStatus() {
        return leetcodeVerificationStatus;
    }

    public Instant getLeetcodeVerifiedAt() {
        return leetcodeVerifiedAt;
    }

    public boolean isEmailVerified() {
        return emailVerified;
    }

    public boolean isLeetcodeEmailEnabled() {
        return leetcodeEmailEnabled;
    }

    public boolean isGfgEmailEnabled() {
        return gfgEmailEnabled;
    }

    public boolean isOnboardingCompleted() {
        return onboardingCompleted;
    }

    public Instant getLastSyncedAt() {
        return lastSyncedAt;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void updateIdentitySnapshot(String name, String email, boolean verified, Instant now) {
        this.studentName = name;
        this.studentEmail = email;
        this.emailVerified = verified;
        this.updatedAt = now;
    }

    public void changeLeetcodeUsername(String newUsername, Instant now) {
        if (!this.leetcodeUsername.equalsIgnoreCase(newUsername)) {
            this.leetcodeUsername = newUsername;
            this.leetcodeUsernameVerified = false;
            this.leetcodeVerificationStatus = "UNVERIFIED";
            this.leetcodeVerifiedAt = null;
            this.updatedAt = now;
        }
    }

    public void recordLeetcodeVerification(String status, boolean exists, Instant checkedAt) {
        if (!"UNAVAILABLE".equals(status)) {
            this.leetcodeUsernameVerified = exists;
            this.leetcodeVerificationStatus = status;
            this.leetcodeVerifiedAt = checkedAt;
            this.updatedAt = checkedAt;
        }
    }

    public void updatePreferences(Boolean leetcodeEnabled, Boolean gfgEnabled, Instant now) {
        if (leetcodeEnabled != null) {
            this.leetcodeEmailEnabled = leetcodeEnabled;
        }
        if (gfgEnabled != null) {
            this.gfgEmailEnabled = gfgEnabled;
        }
        this.updatedAt = now;
    }
}
