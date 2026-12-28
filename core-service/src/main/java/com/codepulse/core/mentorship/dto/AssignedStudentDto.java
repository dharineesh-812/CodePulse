package com.codepulse.core.mentorship.dto;

import com.codepulse.core.mentorship.entity.MentorStudent;
import com.codepulse.core.student.StudentProfile;

import java.time.Instant;
import java.util.UUID;

public record AssignedStudentDto(
        UUID studentProfileId,
        String studentName,
        String leetcodeUsername,
        Instant mentorshipStartedAt,
        Instant lastSyncedAt
) {
    public static AssignedStudentDto from(MentorStudent ms) {
        StudentProfile s = ms.getStudent();
        return new AssignedStudentDto(
                s.getId(),
                s.getStudentName(),
                s.getLeetcodeUsername(),
                ms.getRespondedAt(),
                s.getLastSyncedAt()
        );
    }
}
