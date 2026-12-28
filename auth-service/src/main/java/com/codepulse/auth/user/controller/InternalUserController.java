package com.codepulse.auth.user.controller;

import com.codepulse.auth.exception.ResourceNotFoundException;
import com.codepulse.auth.user.entity.User;
import com.codepulse.auth.user.entity.UserRole;
import com.codepulse.auth.user.service.UserService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Narrowly scoped internal identity endpoints for core-service only.
 * Protected by InternalServiceKeyFilter + ROLE_INTERNAL_SERVICE.
 */
@RestController
@RequestMapping("/internal/users")
@PreAuthorize("hasRole('INTERNAL_SERVICE')")
public class InternalUserController {

    private final UserService userService;

    public InternalUserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping("/{userId}")
    public ResponseEntity<InternalUserResponse> getUserById(@PathVariable String userId) {
        User user = userService.getById(userId);
        return ResponseEntity.ok(InternalUserResponse.from(user));
    }

    @PostMapping("/mentor-lookup")
    public ResponseEntity<InternalUserResponse> lookupMentor(@Valid @RequestBody MentorLookupRequest request) {
        User mentor = userService.findByNormalizedEmail(request.email())
                .filter(user -> user.getRole() == UserRole.MENTOR)
                .orElseThrow(() -> new ResourceNotFoundException("Mentor not found"));
        return ResponseEntity.ok(InternalUserResponse.from(mentor));
    }
}
