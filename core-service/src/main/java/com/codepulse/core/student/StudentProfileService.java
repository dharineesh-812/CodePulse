package com.codepulse.core.student;

import com.codepulse.core.exception.BadRequestException;
import com.codepulse.core.exception.ConflictException;
import com.codepulse.core.exception.ForbiddenOperationException;
import com.codepulse.core.exception.ProfileNotFoundException;
import com.codepulse.core.integration.auth.AuthServiceClient;
import com.codepulse.core.integration.auth.AuthUserIdentity;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.Optional;

@Service
public class StudentProfileService {

    private static final Logger log = LoggerFactory.getLogger(StudentProfileService.class);

    public record CreateProfileResult(StudentProfileResponse profile, boolean created) {
    }

    private final StudentProfileRepository repository;
    private final AuthServiceClient authServiceClient;
    private final Clock clock;

    public StudentProfileService(
            StudentProfileRepository repository,
            AuthServiceClient authServiceClient,
            Clock clock
    ) {
        this.repository = repository;
        this.authServiceClient = authServiceClient;
        this.clock = clock;
    }

    @Transactional
    public CreateProfileResult createProfile(String userId, CreateStudentProfileRequest request) {
        boolean wantLeetcode = Boolean.TRUE.equals(request.getLeetcodeEmailEnabled());
        boolean wantGfg = Boolean.TRUE.equals(request.getGfgEmailEnabled());

        Optional<StudentProfile> existing = repository.findByUserId(userId);
        if (existing.isPresent()) {
            return handleExistingProfile(existing.get(), request.getLeetcodeUsername(), wantLeetcode, wantGfg);
        }

        AuthUserIdentity identity = authServiceClient.getUserById(userId)
                .orElseThrow(() -> new ForbiddenOperationException("Authenticated account could not be verified"));
        validateEligibleStudent(identity);
        validateSubscriptionEligibility(identity.emailVerified(), wantLeetcode, wantGfg);

        Instant now = Instant.now(clock);
        StudentProfile profile = new StudentProfile(
                userId,
                identity.name(),
                identity.email(),
                request.getLeetcodeUsername(),
                identity.emailVerified(),
                wantLeetcode,
                wantGfg,
                true,
                now
        );

        try {
            StudentProfile saved = repository.saveAndFlush(profile);
            return new CreateProfileResult(StudentProfileResponse.from(saved), true);
        } catch (DataIntegrityViolationException ex) {
            // Concurrent creation race: reload and apply idempotency vs conflict rule
            StudentProfile raced = repository.findByUserId(userId)
                    .orElseThrow(() -> new ConflictException("Student profile already exists"));
            return handleExistingProfile(raced, request.getLeetcodeUsername(), wantLeetcode, wantGfg);
        }
    }

    @Transactional(readOnly = true)
    public StudentProfileResponse getProfile(String userId) {
        StudentProfile profile = repository.findByUserId(userId)
                .orElseThrow(() -> new ProfileNotFoundException("Student profile has not been created yet"));
        return StudentProfileResponse.from(profile);
    }

    @Transactional
    public StudentProfileResponse updateProfile(String userId, UpdateStudentProfileRequest request) {
        StudentProfile profile = repository.findByUserId(userId)
                .orElseThrow(() -> new ProfileNotFoundException("Student profile has not been created yet"));

        boolean enablingSubscription = Boolean.TRUE.equals(request.getLeetcodeEmailEnabled())
                || Boolean.TRUE.equals(request.getGfgEmailEnabled());

        Instant now = Instant.now(clock);
        if (enablingSubscription && !profile.isEmailVerified()) {
            AuthUserIdentity identity = authServiceClient.getUserById(userId)
                    .orElseThrow(() -> new ForbiddenOperationException("Authenticated account could not be verified"));
            validateEligibleStudent(identity);
            profile.updateIdentitySnapshot(identity.name(), identity.email(), identity.emailVerified(), now);
            validateSubscriptionEligibility(
                    identity.emailVerified(),
                    Boolean.TRUE.equals(request.getLeetcodeEmailEnabled()),
                    Boolean.TRUE.equals(request.getGfgEmailEnabled())
            );
        }

        if (request.getLeetcodeUsername() != null) {
            String previous = profile.getLeetcodeUsername();
            profile.changeLeetcodeUsername(request.getLeetcodeUsername(), now);
            if (!previous.equalsIgnoreCase(request.getLeetcodeUsername())) {
                log.info("Student {} changed LeetCode username (historical analytics preserved for Phase 7 strategy)",
                        profile.getId());
            }
        }

        profile.updatePreferences(request.getLeetcodeEmailEnabled(), request.getGfgEmailEnabled(), now);
        return StudentProfileResponse.from(repository.save(profile));
    }

    private CreateProfileResult handleExistingProfile(
            StudentProfile existing,
            String requestedUsername,
            boolean wantLeetcode,
            boolean wantGfg
    ) {
        boolean same = existing.getLeetcodeUsername().equalsIgnoreCase(requestedUsername)
                && existing.isLeetcodeEmailEnabled() == wantLeetcode
                && existing.isGfgEmailEnabled() == wantGfg;
        if (same) {
            return new CreateProfileResult(StudentProfileResponse.from(existing), false);
        }
        throw new ConflictException("A student profile already exists with different settings");
    }

    private void validateEligibleStudent(AuthUserIdentity identity) {
        if (!"STUDENT".equals(identity.role())) {
            throw new ForbiddenOperationException("Only student accounts may manage a student profile");
        }
        if ("SUSPENDED".equals(identity.accountStatus()) || "DISABLED".equals(identity.accountStatus())) {
            throw new ForbiddenOperationException("Account is disabled or suspended");
        }
    }

    private void validateSubscriptionEligibility(boolean emailVerified, boolean wantLeetcode, boolean wantGfg) {
        if (!emailVerified && (wantLeetcode || wantGfg)) {
            throw new BadRequestException("Verify your email address before enabling daily challenge emails");
        }
    }
}
