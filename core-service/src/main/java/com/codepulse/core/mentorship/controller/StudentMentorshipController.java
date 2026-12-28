package com.codepulse.core.mentorship.controller;

import com.codepulse.core.mentorship.dto.MentorRequestCreateDto;
import com.codepulse.core.mentorship.dto.MentorshipRecordDto;
import com.codepulse.core.mentorship.dto.PageResponseDto;
import com.codepulse.core.mentorship.dto.StudentMentorOverviewDto;
import com.codepulse.core.mentorship.service.MentorshipService;
import com.codepulse.core.security.RequestRateLimiter;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/student/mentor")
@PreAuthorize("hasRole('STUDENT')")
public class StudentMentorshipController {

    private final MentorshipService mentorshipService;
    private final RequestRateLimiter rateLimiter;

    public StudentMentorshipController(MentorshipService mentorshipService, RequestRateLimiter rateLimiter) {
        this.mentorshipService = mentorshipService;
        this.rateLimiter = rateLimiter;
    }

    @PostMapping("/request")
    public ResponseEntity<MentorshipRecordDto> createRequest(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody MentorRequestCreateDto request
    ) {
        rateLimiter.checkAllowed("mentor-request", jwt.getSubject());
        MentorshipRecordDto created = mentorshipService.createRequest(jwt.getSubject(), request.mentorEmail());
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @GetMapping
    public ResponseEntity<StudentMentorOverviewDto> getOverview(@AuthenticationPrincipal Jwt jwt) {
        return ResponseEntity.ok(mentorshipService.getStudentOverview(jwt.getSubject()));
    }

    @DeleteMapping("/requests/{requestId}")
    public ResponseEntity<MentorshipRecordDto> cancelPendingRequest(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID requestId
    ) {
        return ResponseEntity.ok(mentorshipService.cancelPendingRequest(jwt.getSubject(), requestId));
    }

    @DeleteMapping
    public ResponseEntity<MentorshipRecordDto> removeMentor(@AuthenticationPrincipal Jwt jwt) {
        return ResponseEntity.ok(mentorshipService.revokeByStudent(jwt.getSubject()));
    }

    @GetMapping("/history")
    public ResponseEntity<PageResponseDto<MentorshipRecordDto>> getHistory(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        return ResponseEntity.ok(mentorshipService.getStudentHistory(jwt.getSubject(), page, size));
    }
}
