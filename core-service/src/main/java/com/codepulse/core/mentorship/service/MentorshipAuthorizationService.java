package com.codepulse.core.mentorship.service;

import com.codepulse.core.mentorship.entity.MentorStudent;
import com.codepulse.core.mentorship.entity.MentorshipStatus;
import com.codepulse.core.mentorship.exception.MentorshipException;
import com.codepulse.core.mentorship.repository.MentorStudentRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

/**
 * Reusable resource-level authorization check for mentor-to-student access.
 * Always verifies live database state for an active ACCEPTED relationship.
 * Designed to be reused by future weekly/monthly report endpoints (Phases 7-9).
 */
@Service
public class MentorshipAuthorizationService {

    private final MentorStudentRepository repository;

    public MentorshipAuthorizationService(MentorStudentRepository repository) {
        this.repository = repository;
    }

    @Transactional(readOnly = true)
    public boolean canAccessStudent(String mentorUserId, UUID studentProfileId) {
        if (mentorUserId == null || mentorUserId.isBlank() || studentProfileId == null) {
            return false;
        }
        return repository.existsByMentorUserIdAndStudent_IdAndStatus(
                mentorUserId,
                studentProfileId,
                MentorshipStatus.ACCEPTED
        );
    }

    @Transactional(readOnly = true)
    public MentorStudent requireActiveMentorship(String mentorUserId, UUID studentProfileId) {
        return repository.findByMentorUserIdAndStudent_IdAndStatus(
                mentorUserId,
                studentProfileId,
                MentorshipStatus.ACCEPTED
        ).orElseThrow(() -> new MentorshipException(
                HttpStatus.FORBIDDEN,
                "ACCESS_DENIED",
                "You do not have active mentorship access to this student"
        ));
    }
}
