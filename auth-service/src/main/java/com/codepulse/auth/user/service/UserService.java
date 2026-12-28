package com.codepulse.auth.user.service;

import com.codepulse.auth.exception.ConflictException;
import com.codepulse.auth.exception.ResourceNotFoundException;
import com.codepulse.auth.user.entity.AccountStatus;
import com.codepulse.auth.user.entity.User;
import com.codepulse.auth.user.entity.UserRole;
import com.codepulse.auth.user.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.Locale;
import java.util.Optional;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final Clock clock;

    public UserService(UserRepository userRepository, PasswordEncoder passwordEncoder, Clock clock) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.clock = clock;
    }

    public String normalizeEmail(String email) {
        if (email == null) {
            return "";
        }
        return email.trim().toLowerCase(Locale.ROOT);
    }

    @Transactional
    public User createStudent(String name, String rawEmail, String rawPassword) {
        String normalizedEmail = normalizeEmail(rawEmail);
        if (userRepository.existsByEmail(normalizedEmail)) {
            throw new ConflictException("An account with this email already exists");
        }
        Instant now = Instant.now(clock);
        User user = new User(
                name.trim(),
                normalizedEmail,
                passwordEncoder.encode(rawPassword),
                UserRole.STUDENT,
                false,
                AccountStatus.PENDING_VERIFICATION,
                now
        );
        return userRepository.save(user);
    }

    @Transactional
    public Optional<User> provisionVerifiedAccountIfAbsent(
            String name,
            String rawEmail,
            String rawPassword,
            UserRole role
    ) {
        String normalizedEmail = normalizeEmail(rawEmail);
        if (userRepository.existsByEmail(normalizedEmail)) {
            return Optional.empty();
        }
        Instant now = Instant.now(clock);
        User user = new User(
                name.trim(),
                normalizedEmail,
                passwordEncoder.encode(rawPassword),
                role,
                true,
                AccountStatus.ACTIVE,
                now
        );
        return Optional.of(userRepository.save(user));
    }

    @Transactional(readOnly = true)
    public User getById(String userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
    }

    @Transactional(readOnly = true)
    public Optional<User> findByNormalizedEmail(String rawEmail) {
        return userRepository.findByEmail(normalizeEmail(rawEmail));
    }
}
