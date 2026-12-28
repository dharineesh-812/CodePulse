package com.codepulse.core.student;

import com.codepulse.core.exception.ProfileNotFoundException;
import com.codepulse.core.integration.leetcode.dto.LeetCodeProfileStats;
import com.codepulse.core.integration.leetcode.dto.LeetCodeProfileVerificationResult;
import com.codepulse.core.integration.leetcode.service.LeetCodeService;
import com.codepulse.core.security.RequestRateLimiter;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/student/leetcode")
@PreAuthorize("hasRole('STUDENT')")
public class StudentLeetCodeController {

    private final StudentProfileRepository profileRepository;
    private final LeetCodeService leetCodeService;
    private final RequestRateLimiter rateLimiter;

    public StudentLeetCodeController(
            StudentProfileRepository profileRepository,
            LeetCodeService leetCodeService,
            RequestRateLimiter rateLimiter
    ) {
        this.profileRepository = profileRepository;
        this.leetCodeService = leetCodeService;
        this.rateLimiter = rateLimiter;
    }

    @PostMapping("/verify")
    @Transactional
    public ResponseEntity<LeetCodeProfileVerificationResult> verifyOwnUsername(@AuthenticationPrincipal Jwt jwt) {
        rateLimiter.checkAllowed("leetcode-verify", jwt.getSubject());
        StudentProfile profile = profileRepository.findByUserId(jwt.getSubject())
                .orElseThrow(() -> new ProfileNotFoundException("Complete your student profile before verifying your username"));

        LeetCodeProfileVerificationResult result = leetCodeService.verifyPublicProfile(profile.getLeetcodeUsername());
        // Never overwrite valid profile state with UNAVAILABLE when the external service is down.
        profile.recordLeetcodeVerification(
                result.status().name(),
                result.publicProfileExists(),
                result.checkedAt()
        );
        profileRepository.save(profile);
        return ResponseEntity.ok(result);
    }

    @GetMapping("/stats")
    @Transactional(readOnly = true)
    public ResponseEntity<LeetCodeProfileStats> getOwnStats(@AuthenticationPrincipal Jwt jwt) {
        StudentProfile profile = profileRepository.findByUserId(jwt.getSubject())
                .orElseThrow(() -> new ProfileNotFoundException("Student profile has not been created yet"));
        LeetCodeProfileStats stats = leetCodeService.fetchProfileStats(profile.getLeetcodeUsername());
        return ResponseEntity.ok(stats);
    }
}
