package com.codepulse.core.mentorship.dto;

import com.codepulse.core.mentorship.entity.MentorStudent;
import com.codepulse.core.mentorship.entity.MentorshipStatus;
import com.codepulse.core.student.StudentProfile;

import java.time.Instant;
import java.util.UUID;

public record MentorIncomingRequestDto(
        UUID requestId,
        UUID studentProfileId,
        String studentName,
        String studentEmail,
        String leetcodeUsername,
        MentorshipStatus status,
        Instant requestedAt
) {
    public static MentorIncomingRequestDto from(MentorStudent ms) {
        StudentProfile s = ms.getStudent();
        return new MentorIncomingRequestDto(
                ms.getId(),
                s.getId(),
                s.getStudentName(),
                s.getStudentEmail(),
                s.getLeetcodeUsername(),
                ms.getStatus(),
                ms.getRequestedAt()
        );
    }
}
