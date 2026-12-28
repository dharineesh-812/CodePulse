package com.codepulse.core.mentor;

import com.codepulse.core.mentorship.dto.AssignedStudentDto;
import com.codepulse.core.mentorship.dto.MentorIncomingRequestDto;
import com.codepulse.core.mentorship.dto.MentorshipRecordDto;
import com.codepulse.core.mentorship.dto.PageResponseDto;
import com.codepulse.core.mentorship.service.MentorshipService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/mentor")
@PreAuthorize("hasRole('MENTOR')")
public class MentorController {

    private final MentorshipService mentorshipService;

    public MentorController(MentorshipService mentorshipService) {
        this.mentorshipService = mentorshipService;
    }

    @GetMapping("/requests")
    public ResponseEntity<PageResponseDto<MentorIncomingRequestDto>> getPendingRequests(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        return ResponseEntity.ok(mentorshipService.getPendingRequestsForMentor(jwt.getSubject(), page, size));
    }

    @PatchMapping("/requests/{requestId}/accept")
    public ResponseEntity<MentorIncomingRequestDto> acceptRequest(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID requestId
    ) {
        return ResponseEntity.ok(mentorshipService.acceptRequest(jwt.getSubject(), requestId));
    }

    @PatchMapping("/requests/{requestId}/reject")
    public ResponseEntity<MentorIncomingRequestDto> rejectRequest(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID requestId
    ) {
        return ResponseEntity.ok(mentorshipService.rejectRequest(jwt.getSubject(), requestId));
    }

    @GetMapping("/students")
    public ResponseEntity<PageResponseDto<AssignedStudentDto>> getAssignedStudents(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam(defaultValue = "") String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        return ResponseEntity.ok(mentorshipService.getAssignedStudents(jwt.getSubject(), search, page, size));
    }

    @GetMapping("/students/{studentId}")
    public ResponseEntity<AssignedStudentDto> getAssignedStudentDetails(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID studentId
    ) {
        return ResponseEntity.ok(mentorshipService.getAssignedStudentDetails(jwt.getSubject(), studentId));
    }

    @DeleteMapping("/students/{studentId}")
    public ResponseEntity<MentorshipRecordDto> endMentorship(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID studentId
    ) {
        return ResponseEntity.ok(mentorshipService.revokeByMentor(jwt.getSubject(), studentId));
    }
}
