package com.codepulse.core.mentorship.dto;

public record StudentMentorOverviewDto(
        String currentStatus,
        MentorshipRecordDto activeMentor,
        MentorshipRecordDto pendingRequest,
        MentorshipRecordDto latestEndedRequest
) {
}
