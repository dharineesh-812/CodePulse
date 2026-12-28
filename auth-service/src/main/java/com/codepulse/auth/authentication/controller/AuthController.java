package com.codepulse.auth.authentication.controller;

import com.codepulse.auth.authentication.dto.AuthResponse;
import com.codepulse.auth.authentication.dto.ForgotPasswordRequest;
import com.codepulse.auth.authentication.dto.LoginRequest;
import com.codepulse.auth.authentication.dto.MessageResponse;
import com.codepulse.auth.authentication.dto.RegisterRequest;
import com.codepulse.auth.authentication.dto.RegisterResponse;
import com.codepulse.auth.authentication.dto.ResendVerificationRequest;
import com.codepulse.auth.authentication.dto.ResetPasswordRequest;
import com.codepulse.auth.authentication.dto.UserResponse;
import com.codepulse.auth.authentication.dto.VerifyEmailRequest;
import com.codepulse.auth.authentication.service.AuthenticationService;
import com.codepulse.auth.config.AuthProperties;
import com.codepulse.auth.security.RateLimiterService;
import com.codepulse.auth.token.TokenHashUtil;
import com.codepulse.auth.verification.PasswordResetService;
import com.codepulse.auth.verification.VerificationService;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Duration;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private static final String GENERIC_VERIFICATION_SENT =
            "If an unverified account exists for that email, a verification link has been sent.";
    private static final String GENERIC_RESET_SENT =
            "If an account exists for that email, a password reset link has been sent.";

    private final AuthenticationService authenticationService;
    private final VerificationService verificationService;
    private final PasswordResetService passwordResetService;
    private final RateLimiterService rateLimiterService;
    private final AuthProperties authProperties;

    public AuthController(
            AuthenticationService authenticationService,
            VerificationService verificationService,
            PasswordResetService passwordResetService,
            RateLimiterService rateLimiterService,
            AuthProperties authProperties
    ) {
        this.authenticationService = authenticationService;
        this.verificationService = verificationService;
        this.passwordResetService = passwordResetService;
        this.rateLimiterService = rateLimiterService;
        this.authProperties = authProperties;
    }

    @PostMapping("/register")
    public ResponseEntity<RegisterResponse> register(@Valid @RequestBody RegisterRequest request) {
        RegisterResponse response = authenticationService.registerStudent(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(
            @Valid @RequestBody LoginRequest request,
            HttpServletResponse response
    ) {
        AuthenticationService.SessionTokens session = authenticationService.login(request);
        addSessionCookies(response, session.refreshToken().rawToken());
        return ResponseEntity.ok(session.authResponse());
    }

    @PostMapping("/refresh")
    public ResponseEntity<AuthResponse> refresh(HttpServletRequest request, HttpServletResponse response) {
        String rawRefreshToken = readCookie(request, authProperties.cookie().refreshName());
        AuthenticationService.SessionTokens session = authenticationService.refresh(rawRefreshToken);
        addSessionCookies(response, session.refreshToken().rawToken());
        return ResponseEntity.ok(session.authResponse());
    }

    @PostMapping("/logout")
    public ResponseEntity<MessageResponse> logout(HttpServletRequest request, HttpServletResponse response) {
        String rawRefreshToken = readCookie(request, authProperties.cookie().refreshName());
        authenticationService.logout(rawRefreshToken);
        clearSessionCookies(response);
        return ResponseEntity.ok(new MessageResponse("Logged out successfully"));
    }

    @GetMapping("/me")
    public ResponseEntity<UserResponse> me(@AuthenticationPrincipal Jwt jwt) {
        return ResponseEntity.ok(authenticationService.getCurrentUser(jwt.getSubject()));
    }

    @PostMapping("/verify-email")
    public ResponseEntity<MessageResponse> verifyEmail(
            @Valid @RequestBody VerifyEmailRequest request,
            HttpServletRequest servletRequest
    ) {
        rateLimiterService.checkAllowed("verify-email", servletRequest.getRemoteAddr());
        verificationService.verifyEmail(request.token());
        return ResponseEntity.ok(new MessageResponse("Email verified successfully"));
    }

    @PostMapping("/resend-verification")
    public ResponseEntity<MessageResponse> resendVerification(
            @Valid @RequestBody ResendVerificationRequest request,
            HttpServletRequest servletRequest
    ) {
        rateLimiterService.checkAllowed("resend-verification", rateLimitKey(servletRequest, request.email()));
        verificationService.resendIfUnverified(request.email());
        return ResponseEntity.ok(new MessageResponse(GENERIC_VERIFICATION_SENT));
    }

    @PostMapping("/forgot-password")
    public ResponseEntity<MessageResponse> forgotPassword(
            @Valid @RequestBody ForgotPasswordRequest request,
            HttpServletRequest servletRequest
    ) {
        rateLimiterService.checkAllowed("forgot-password", rateLimitKey(servletRequest, request.email()));
        passwordResetService.requestResetIfExists(request.email());
        return ResponseEntity.ok(new MessageResponse(GENERIC_RESET_SENT));
    }

    @PostMapping("/reset-password")
    public ResponseEntity<MessageResponse> resetPassword(
            @Valid @RequestBody ResetPasswordRequest request,
            HttpServletRequest servletRequest
    ) {
        rateLimiterService.checkAllowed("reset-password", servletRequest.getRemoteAddr());
        passwordResetService.resetPassword(request.token(), request.newPassword());
        return ResponseEntity.ok(new MessageResponse("Password has been reset successfully"));
    }

    private void addSessionCookies(HttpServletResponse response, String rawRefreshToken) {
        Duration refreshMaxAge = authProperties.jwt().refreshTokenExpiration();
        ResponseCookie refreshCookie = ResponseCookie.from(authProperties.cookie().refreshName(), rawRefreshToken)
                .httpOnly(true)
                .secure(authProperties.cookie().secure())
                .sameSite(authProperties.cookie().sameSite())
                .path(authProperties.cookie().path())
                .maxAge(refreshMaxAge)
                .build();

        String csrfToken = TokenHashUtil.generateRawToken();
        ResponseCookie csrfCookie = ResponseCookie.from(authProperties.cookie().csrfName(), csrfToken)
                .httpOnly(false)
                .secure(authProperties.cookie().secure())
                .sameSite(authProperties.cookie().sameSite())
                .path("/")
                .maxAge(refreshMaxAge)
                .build();

        response.addHeader(HttpHeaders.SET_COOKIE, refreshCookie.toString());
        response.addHeader(HttpHeaders.SET_COOKIE, csrfCookie.toString());
    }

    private void clearSessionCookies(HttpServletResponse response) {
        ResponseCookie refreshCookie = ResponseCookie.from(authProperties.cookie().refreshName(), "")
                .httpOnly(true)
                .secure(authProperties.cookie().secure())
                .sameSite(authProperties.cookie().sameSite())
                .path(authProperties.cookie().path())
                .maxAge(0)
                .build();

        ResponseCookie csrfCookie = ResponseCookie.from(authProperties.cookie().csrfName(), "")
                .httpOnly(false)
                .secure(authProperties.cookie().secure())
                .sameSite(authProperties.cookie().sameSite())
                .path("/")
                .maxAge(0)
                .build();

        response.addHeader(HttpHeaders.SET_COOKIE, refreshCookie.toString());
        response.addHeader(HttpHeaders.SET_COOKIE, csrfCookie.toString());
    }

    private String readCookie(HttpServletRequest request, String name) {
        Cookie[] cookies = request.getCookies();
        if (cookies == null) {
            return null;
        }
        for (Cookie cookie : cookies) {
            if (name.equals(cookie.getName())) {
                return cookie.getValue();
            }
        }
        return null;
    }

    private String rateLimitKey(HttpServletRequest request, String email) {
        String normalized = email == null ? "" : email.trim().toLowerCase(java.util.Locale.ROOT);
        return request.getRemoteAddr() + ":" + TokenHashUtil.sha256Hex(normalized);
    }
}
