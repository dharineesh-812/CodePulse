package com.codepulse.core.mentorship.dto;

import com.codepulse.core.mentorship.entity.MentorStudent;
import com.codepulse.core.mentorship.entity.MentorshipStatus;

import java.time.Instant;
import java.util.UUID;

public record MentorshipRecordDto(
        UUID id,
        String mentorUserId,
        String mentorName,
        String mentorEmail,
        MentorshipStatus status,
        Instant requestedAt,
        Instant respondedAt,
        Instant endedAt,
        Instant updatedAt
) {
    public static MentorshipRecordDto from(MentorStudent ms) {
        return new MentorshipRecordDto(
                ms.getId(),
                ms.getMentorUserId(),
                ms.getMentorName(),
                ms.getMentorEmail(),
                ms.getStatus(),
                ms.getRequestedAt(),
                ms.getRespondedAt(),
                ms.getEndedAt(),
                ms.getUpdatedAt()
        );
    }
}
