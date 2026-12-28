package com.codepulse.core.mentorship.service;

import com.codepulse.core.exception.ProfileNotFoundException;
import com.codepulse.core.integration.auth.AuthServiceClient;
import com.codepulse.core.integration.auth.AuthUserIdentity;
import com.codepulse.core.mentorship.dto.AssignedStudentDto;
import com.codepulse.core.mentorship.dto.MentorIncomingRequestDto;
import com.codepulse.core.mentorship.dto.MentorshipRecordDto;
import com.codepulse.core.mentorship.dto.PageResponseDto;
import com.codepulse.core.mentorship.dto.StudentMentorOverviewDto;
import com.codepulse.core.mentorship.entity.MentorStudent;
import com.codepulse.core.mentorship.entity.MentorshipStatus;
import com.codepulse.core.mentorship.exception.MentorshipException;
import com.codepulse.core.mentorship.repository.MentorStudentRepository;
import com.codepulse.core.student.StudentProfile;
import com.codepulse.core.student.StudentProfileRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.UUID;

@Service
public class MentorshipService {

    private static final int MAX_PAGE_SIZE = 50;

    private final MentorStudentRepository mentorshipRepository;
    private final StudentProfileRepository studentProfileRepository;
    private final AuthServiceClient authServiceClient;
    private final MentorshipAuthorizationService authorizationService;
    private final Clock clock;

    public MentorshipService(
            MentorStudentRepository mentorshipRepository,
            StudentProfileRepository studentProfileRepository,
            AuthServiceClient authServiceClient,
            MentorshipAuthorizationService authorizationService,
            Clock clock
    ) {
        this.mentorshipRepository = mentorshipRepository;
        this.studentProfileRepository = studentProfileRepository;
        this.authServiceClient = authServiceClient;
        this.authorizationService = authorizationService;
        this.clock = clock;
    }

    @Transactional
    public MentorshipRecordDto createRequest(String studentUserId, String mentorEmail) {
        StudentProfile student = studentProfileRepository.findByUserIdForUpdate(studentUserId)
                .orElseThrow(() -> new ProfileNotFoundException(
                        "Complete your student profile before requesting a mentor"
                ));

        if (!student.isOnboardingCompleted()) {
            throw new ProfileNotFoundException("Complete your student profile before requesting a mentor");
        }

        if (mentorshipRepository.existsByStudent_IdAndStatus(student.getId(), MentorshipStatus.ACCEPTED)) {
            throw new MentorshipException(
                    HttpStatus.CONFLICT,
                    "ACTIVE_MENTOR_EXISTS",
                    "You already have an active mentor. Remove your current mentor before requesting another."
            );
        }

        if (mentorshipRepository.existsByStudent_IdAndStatus(student.getId(), MentorshipStatus.PENDING)) {
            throw new MentorshipException(
                    HttpStatus.CONFLICT,
                    "PENDING_REQUEST_EXISTS",
                    "You already have a pending mentorship request. Cancel it before requesting another mentor."
            );
        }

        if (student.getStudentEmail() != null && student.getStudentEmail().equalsIgnoreCase(mentorEmail)) {
            throw new MentorshipException(
                    HttpStatus.NOT_FOUND,
                    "MENTOR_NOT_AVAILABLE",
                    "No eligible mentor account was found for that email address."
            );
        }

        AuthUserIdentity mentor = authServiceClient.lookupMentorByEmail(mentorEmail)
                .orElseThrow(() -> new MentorshipException(
                        HttpStatus.NOT_FOUND,
                        "MENTOR_NOT_AVAILABLE",
                        "No eligible mentor account was found for that email address."
                ));

        if (mentor.userId().equals(studentUserId) || !"MENTOR".equals(mentor.role())) {
            throw new MentorshipException(
                    HttpStatus.NOT_FOUND,
                    "MENTOR_NOT_AVAILABLE",
                    "No eligible mentor account was found for that email address."
            );
        }

        if (!mentor.emailVerified() || !"ACTIVE".equals(mentor.accountStatus())) {
            throw new MentorshipException(
                    HttpStatus.BAD_REQUEST,
                    "MENTOR_NOT_ELIGIBLE",
                    "The requested mentor account is not currently eligible to receive mentorship requests."
            );
        }

        Instant now = Instant.now(clock);
        MentorStudent record = new MentorStudent(
                student,
                mentor.userId(),
                mentor.name(),
                mentor.email(),
                now
        );

        try {
            return MentorshipRecordDto.from(mentorshipRepository.saveAndFlush(record));
        } catch (DataIntegrityViolationException ex) {
            throw new MentorshipException(
                    HttpStatus.CONFLICT,
                    "PENDING_REQUEST_EXISTS",
                    "A pending or active mentorship already exists for your account."
            );
        }
    }

    @Transactional(readOnly = true)
    public StudentMentorOverviewDto getStudentOverview(String studentUserId) {
        StudentProfile student = studentProfileRepository.findByUserId(studentUserId)
                .orElseThrow(() -> new ProfileNotFoundException("Student profile has not been created yet"));

        MentorshipRecordDto active = mentorshipRepository
                .findFirstByStudent_IdAndStatus(student.getId(), MentorshipStatus.ACCEPTED)
                .map(MentorshipRecordDto::from)
                .orElse(null);

        MentorshipRecordDto pending = mentorshipRepository
                .findFirstByStudent_IdAndStatus(student.getId(), MentorshipStatus.PENDING)
                .map(MentorshipRecordDto::from)
                .orElse(null);

        MentorshipRecordDto latestEnded = null;
        if (active == null && pending == null) {
            latestEnded = mentorshipRepository
                    .findFirstByStudent_IdOrderByRequestedAtDesc(student.getId())
                    .filter(ms -> ms.getStatus() != MentorshipStatus.ACCEPTED
                            && ms.getStatus() != MentorshipStatus.PENDING)
                    .map(MentorshipRecordDto::from)
                    .orElse(null);
        }

        String currentStatus = active != null
                ? MentorshipStatus.ACCEPTED.name()
                : pending != null
                ? MentorshipStatus.PENDING.name()
                : latestEnded != null
                ? latestEnded.status().name()
                : "NONE";

        return new StudentMentorOverviewDto(currentStatus, active, pending, latestEnded);
    }

    @Transactional
    public MentorshipRecordDto cancelPendingRequest(String studentUserId, UUID requestId) {
        MentorStudent request = mentorshipRepository.findByIdForUpdate(requestId)
                .orElseThrow(() -> new MentorshipException(
                        HttpStatus.NOT_FOUND,
                        "MENTORSHIP_NOT_FOUND",
                        "Mentorship request not found"
                ));

        if (!request.getStudent().getUserId().equals(studentUserId)) {
            throw new MentorshipException(
                    HttpStatus.FORBIDDEN,
                    "ACCESS_DENIED",
                    "You are not authorized to cancel this request"
            );
        }

        request.cancel(Instant.now(clock));
        return MentorshipRecordDto.from(mentorshipRepository.saveAndFlush(request));
    }

    @Transactional
    public MentorshipRecordDto revokeByStudent(String studentUserId) {
        StudentProfile student = studentProfileRepository.findByUserIdForUpdate(studentUserId)
                .orElseThrow(() -> new ProfileNotFoundException("Student profile has not been created yet"));

        MentorStudent active = mentorshipRepository
                .findFirstByStudent_IdAndStatus(student.getId(), MentorshipStatus.ACCEPTED)
                .orElseThrow(() -> new MentorshipException(
                        HttpStatus.NOT_FOUND,
                        "MENTORSHIP_NOT_FOUND",
                        "No active mentorship found"
                ));

        active.revoke(Instant.now(clock));
        return MentorshipRecordDto.from(mentorshipRepository.saveAndFlush(active));
    }

    @Transactional(readOnly = true)
    public PageResponseDto<MentorshipRecordDto> getStudentHistory(String studentUserId, int page, int size) {
        StudentProfile student = studentProfileRepository.findByUserId(studentUserId)
                .orElseThrow(() -> new ProfileNotFoundException("Student profile has not been created yet"));

        Page<MentorStudent> result = mentorshipRepository.findHistoryByStudentId(
                student.getId(),
                toPageRequest(page, size)
        );
        return new PageResponseDto<>(
                result.getContent().stream().map(MentorshipRecordDto::from).toList(),
                result.getNumber(),
                result.getSize(),
                result.getTotalElements(),
                result.getTotalPages()
        );
    }

    @Transactional(readOnly = true)
    public PageResponseDto<MentorIncomingRequestDto> getPendingRequestsForMentor(
            String mentorUserId,
            int page,
            int size
    ) {
        Page<MentorStudent> result = mentorshipRepository.findByMentorUserIdAndStatus(
                mentorUserId,
                MentorshipStatus.PENDING,
                toPageRequest(page, size)
        );
        return new PageResponseDto<>(
                result.getContent().stream().map(MentorIncomingRequestDto::from).toList(),
                result.getNumber(),
                result.getSize(),
                result.getTotalElements(),
                result.getTotalPages()
        );
    }

    @Transactional
    public MentorIncomingRequestDto acceptRequest(String mentorUserId, UUID requestId) {
        MentorStudent request = mentorshipRepository.findByIdForUpdate(requestId)
                .orElseThrow(() -> new MentorshipException(
                        HttpStatus.NOT_FOUND,
                        "MENTORSHIP_NOT_FOUND",
                        "Mentorship request not found"
                ));

        if (!request.getMentorUserId().equals(mentorUserId)) {
            throw new MentorshipException(
                    HttpStatus.FORBIDDEN,
                    "ACCESS_DENIED",
                    "You are not authorized to respond to this request"
            );
        }

        if (request.getStatus() != MentorshipStatus.PENDING) {
            throw new MentorshipException(
                    HttpStatus.CONFLICT,
                    "INVALID_MENTORSHIP_TRANSITION",
                    "Only pending requests can be accepted"
            );
        }

        AuthUserIdentity mentorIdentity = authServiceClient.getUserById(mentorUserId)
                .orElseThrow(() -> new MentorshipException(
                        HttpStatus.FORBIDDEN,
                        "MENTOR_NOT_ELIGIBLE",
                        "Your mentor account could not be verified"
                ));
        if (!"MENTOR".equals(mentorIdentity.role())
                || !mentorIdentity.emailVerified()
                || !"ACTIVE".equals(mentorIdentity.accountStatus())) {
            throw new MentorshipException(
                    HttpStatus.FORBIDDEN,
                    "MENTOR_NOT_ELIGIBLE",
                    "Your mentor account is not currently eligible to accept requests"
            );
        }

        // Lock student row so concurrent approvals for the same student serialize cleanly
        StudentProfile student = studentProfileRepository.findByIdForUpdate(request.getStudent().getId())
                .orElseThrow(() -> new ProfileNotFoundException("Student profile not found"));

        if (mentorshipRepository.existsByStudent_IdAndStatus(student.getId(), MentorshipStatus.ACCEPTED)) {
            throw new MentorshipException(
                    HttpStatus.CONFLICT,
                    "ACTIVE_MENTOR_EXISTS",
                    "This student already has an active mentor"
            );
        }

        request.accept(Instant.now(clock));
        try {
            return MentorIncomingRequestDto.from(mentorshipRepository.saveAndFlush(request));
        } catch (DataIntegrityViolationException ex) {
            throw new MentorshipException(
                    HttpStatus.CONFLICT,
                    "ACTIVE_MENTOR_EXISTS",
                    "This student already has an active mentor"
            );
        }
    }

    @Transactional
    public MentorIncomingRequestDto rejectRequest(String mentorUserId, UUID requestId) {
        MentorStudent request = mentorshipRepository.findByIdForUpdate(requestId)
                .orElseThrow(() -> new MentorshipException(
                        HttpStatus.NOT_FOUND,
                        "MENTORSHIP_NOT_FOUND",
                        "Mentorship request not found"
                ));

        if (!request.getMentorUserId().equals(mentorUserId)) {
            throw new MentorshipException(
                    HttpStatus.FORBIDDEN,
                    "ACCESS_DENIED",
                    "You are not authorized to respond to this request"
            );
        }

        request.reject(Instant.now(clock));
        return MentorIncomingRequestDto.from(mentorshipRepository.saveAndFlush(request));
    }

    @Transactional(readOnly = true)
    public PageResponseDto<AssignedStudentDto> getAssignedStudents(
            String mentorUserId,
            String search,
            int page,
            int size
    ) {
        String normalizedSearch = search == null ? "" : search.trim();
        Page<MentorStudent> result = mentorshipRepository.searchAssignedStudents(
                mentorUserId,
                MentorshipStatus.ACCEPTED,
                normalizedSearch,
                toPageRequest(page, size)
        );
        return new PageResponseDto<>(
                result.getContent().stream().map(AssignedStudentDto::from).toList(),
                result.getNumber(),
                result.getSize(),
                result.getTotalElements(),
                result.getTotalPages()
        );
    }

    @Transactional(readOnly = true)
    public AssignedStudentDto getAssignedStudentDetails(String mentorUserId, UUID studentProfileId) {
        MentorStudent active = authorizationService.requireActiveMentorship(mentorUserId, studentProfileId);
        return AssignedStudentDto.from(active);
    }

    @Transactional
    public MentorshipRecordDto revokeByMentor(String mentorUserId, UUID studentProfileId) {
        MentorStudent active = authorizationService.requireActiveMentorship(mentorUserId, studentProfileId);
        active.revoke(Instant.now(clock));
        return MentorshipRecordDto.from(mentorshipRepository.saveAndFlush(active));
    }

    private PageRequest toPageRequest(int page, int size) {
        int safePage = Math.max(0, page);
        int safeSize = Math.min(MAX_PAGE_SIZE, Math.max(1, size));
        return PageRequest.of(safePage, safeSize);
    }
}
