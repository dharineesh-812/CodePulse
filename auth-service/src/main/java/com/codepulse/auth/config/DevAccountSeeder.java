package com.codepulse.auth.config;

import com.codepulse.auth.user.entity.UserRole;
import com.codepulse.auth.user.service.UserService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/**
 * Optional idempotent dev-only account provisioning.
 * Strictly disabled in production and requires passwords from environment variables.
 */
@Component
@Profile("dev")
@ConditionalOnProperty(name = "codepulse.auth.dev-seed.enabled", havingValue = "true")
public class DevAccountSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DevAccountSeeder.class);

    private final UserService userService;
    private final AuthProperties authProperties;

    public DevAccountSeeder(UserService userService, AuthProperties authProperties) {
        this.userService = userService;
        this.authProperties = authProperties;
    }

    @Override
    public void run(ApplicationArguments args) {
        AuthProperties.DevSeedProperties seed = authProperties.devSeed();
        seedAccount("Demo Student", seed.studentEmail(), seed.studentPassword(), UserRole.STUDENT, "DEV_STUDENT_PASSWORD");
        seedAccount("Demo Mentor", seed.mentorEmail(), seed.mentorPassword(), UserRole.MENTOR, "DEV_MENTOR_PASSWORD");
    }

    private void seedAccount(String name, String email, String password, UserRole role, String envVarName) {
        if (password == null || password.isBlank()) {
            log.warn("Skipping dev seed for {} ({}): {} is not set", role, email, envVarName);
            return;
        }
        userService.provisionVerifiedAccountIfAbsent(name, email, password, role)
                .ifPresentOrElse(
                        user -> log.info("Provisioned dev {} account: {}", role, user.getEmail()),
                        () -> log.info("Dev {} account already exists: {}", role, email)
                );
    }
}
