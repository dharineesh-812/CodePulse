package com.codepulse.core.student;

import java.time.Instant;
import java.util.UUID;

public record StudentProfileResponse(
        UUID id,
        String userId,
        String leetcodeUsername,
        boolean leetcodeUsernameVerified,
        String leetcodeVerificationStatus,
        Instant leetcodeVerifiedAt,
        boolean emailVerified,
        boolean leetcodeEmailEnabled,
        boolean gfgEmailEnabled,
        boolean onboardingCompleted,
        Instant lastSyncedAt,
        Instant createdAt,
        Instant updatedAt
) {
    public static StudentProfileResponse from(StudentProfile profile) {
        return new StudentProfileResponse(
                profile.getId(),
                profile.getUserId(),
                profile.getLeetcodeUsername(),
                profile.isLeetcodeUsernameVerified(),
                profile.getLeetcodeVerificationStatus(),
                profile.getLeetcodeVerifiedAt(),
                profile.isEmailVerified(),
                profile.isLeetcodeEmailEnabled(),
                profile.isGfgEmailEnabled(),
                profile.isOnboardingCompleted(),
                profile.getLastSyncedAt(),
                profile.getCreatedAt(),
                profile.getUpdatedAt()
        );
    }
}
