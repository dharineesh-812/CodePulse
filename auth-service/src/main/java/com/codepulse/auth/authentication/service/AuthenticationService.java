package com.codepulse.auth.authentication.service;

import com.codepulse.auth.authentication.dto.AuthResponse;
import com.codepulse.auth.authentication.dto.LoginRequest;
import com.codepulse.auth.authentication.dto.RegisterRequest;
import com.codepulse.auth.authentication.dto.RegisterResponse;
import com.codepulse.auth.authentication.dto.UserResponse;
import com.codepulse.auth.config.AuthProperties;
import com.codepulse.auth.exception.AccountDisabledException;
import com.codepulse.auth.exception.AuthenticationFailedException;
import com.codepulse.auth.security.JwtService;
import com.codepulse.auth.token.RefreshTokenService;
import com.codepulse.auth.user.entity.AccountStatus;
import com.codepulse.auth.user.entity.User;
import com.codepulse.auth.user.service.UserService;
import com.codepulse.auth.verification.VerificationService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class AuthenticationService {

    public record SessionTokens(AuthResponse authResponse, RefreshTokenService.IssuedRefreshToken refreshToken) {
    }

    private final UserService userService;
    private final VerificationService verificationService;
    private final RefreshTokenService refreshTokenService;
    private final JwtService jwtService;
    private final PasswordEncoder passwordEncoder;
    private final AuthProperties authProperties;
    private final String dummyBcryptHash;

    public AuthenticationService(
            UserService userService,
            VerificationService verificationService,
            RefreshTokenService refreshTokenService,
            JwtService jwtService,
            PasswordEncoder passwordEncoder,
            AuthProperties authProperties
    ) {
        this.userService = userService;
        this.verificationService = verificationService;
        this.refreshTokenService = refreshTokenService;
        this.jwtService = jwtService;
        this.passwordEncoder = passwordEncoder;
        this.authProperties = authProperties;
        this.dummyBcryptHash = passwordEncoder.encode("timing-mitigation-" + UUID.randomUUID());
    }

    @Transactional
    public RegisterResponse registerStudent(RegisterRequest request) {
        User student = userService.createStudent(request.name(), request.email(), request.password());
        verificationService.issueVerificationToken(student);
        return new RegisterResponse(
                "Registration successful. Please verify your email address.",
                UserResponse.from(student)
        );
    }

    @Transactional
    public SessionTokens login(LoginRequest request) {
        User user = userService.findByNormalizedEmail(request.email()).orElse(null);
        if (user == null) {
            passwordEncoder.matches(request.password(), dummyBcryptHash);
            throw new AuthenticationFailedException("Invalid email or password");
        }
        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new AuthenticationFailedException("Invalid email or password");
        }
        validateAccountCanLogin(user);

        JwtService.IssuedAccessToken accessToken = jwtService.issueAccessToken(user);
        RefreshTokenService.IssuedRefreshToken refreshToken = refreshTokenService.issue(user);
        AuthResponse response = new AuthResponse(
                accessToken.tokenValue(),
                "Bearer",
                accessToken.expiresInSeconds(),
                UserResponse.from(user)
        );
        return new SessionTokens(response, refreshToken);
    }

    @Transactional
    public SessionTokens refresh(String rawRefreshToken) {
        RefreshTokenService.RotationResult rotated = refreshTokenService.rotate(rawRefreshToken);
        User user = rotated.user();
        validateAccountCanLogin(user);

        JwtService.IssuedAccessToken accessToken = jwtService.issueAccessToken(user);
        AuthResponse response = new AuthResponse(
                accessToken.tokenValue(),
                "Bearer",
                accessToken.expiresInSeconds(),
                UserResponse.from(user)
        );
        return new SessionTokens(response, rotated.newRefreshToken());
    }

    @Transactional
    public void logout(String rawRefreshToken) {
        refreshTokenService.revokeIfPresent(rawRefreshToken);
    }

    @Transactional(readOnly = true)
    public UserResponse getCurrentUser(String userId) {
        return UserResponse.from(userService.getById(userId));
    }

    private void validateAccountCanLogin(User user) {
        if (user.getAccountStatus() == AccountStatus.SUSPENDED
                || user.getAccountStatus() == AccountStatus.DISABLED) {
            throw new AccountDisabledException("Account is disabled or suspended");
        }
        if (authProperties.requireVerifiedEmailForLogin() && !user.isEmailVerified()) {
            throw new AccountDisabledException("Please verify your email address before signing in");
        }
    }
}
