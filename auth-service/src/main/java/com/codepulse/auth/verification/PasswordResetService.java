package com.codepulse.auth.verification;

import com.codepulse.auth.config.AuthProperties;
import com.codepulse.auth.exception.InvalidTokenException;
import com.codepulse.auth.token.RefreshTokenService;
import com.codepulse.auth.token.TokenHashUtil;
import com.codepulse.auth.user.entity.User;
import com.codepulse.auth.user.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.Locale;

@Service
public class PasswordResetService {

    private final PasswordResetTokenRepository tokenRepository;
    private final UserRepository userRepository;
    private final RefreshTokenService refreshTokenService;
    private final VerificationMailService mailService;
    private final PasswordEncoder passwordEncoder;
    private final AuthProperties authProperties;
    private final Clock clock;

    public PasswordResetService(
            PasswordResetTokenRepository tokenRepository,
            UserRepository userRepository,
            RefreshTokenService refreshTokenService,
            VerificationMailService mailService,
            PasswordEncoder passwordEncoder,
            AuthProperties authProperties,
            Clock clock
    ) {
        this.tokenRepository = tokenRepository;
        this.userRepository = userRepository;
        this.refreshTokenService = refreshTokenService;
        this.mailService = mailService;
        this.passwordEncoder = passwordEncoder;
        this.authProperties = authProperties;
        this.clock = clock;
    }

    @Transactional
    public void requestResetIfExists(String rawEmail) {
        if (rawEmail == null || rawEmail.isBlank()) {
            return;
        }
        String normalizedEmail = rawEmail.trim().toLowerCase(Locale.ROOT);
        userRepository.findByEmail(normalizedEmail).ifPresent(this::issueResetToken);
    }

    @Transactional
    public String issueResetToken(User user) {
        Instant now = Instant.now(clock);
        tokenRepository.invalidateUnusedByUserId(user.getId(), now);

        String rawToken = TokenHashUtil.generateRawToken();
        String tokenHash = TokenHashUtil.sha256Hex(rawToken);
        Instant expiresAt = now.plus(authProperties.verification().passwordResetExpiration());
        tokenRepository.save(new PasswordResetToken(user, tokenHash, expiresAt, now));

        mailService.sendPasswordResetEmail(user.getEmail(), user.getName(), rawToken);
        return rawToken;
    }

    @Transactional
    public void resetPassword(String rawToken, String newPassword) {
        if (rawToken == null || rawToken.isBlank()) {
            throw new InvalidTokenException("Password reset token is invalid or expired");
        }
        Instant now = Instant.now(clock);
        String tokenHash = TokenHashUtil.sha256Hex(rawToken);
        PasswordResetToken token = tokenRepository.findByTokenHashWithUser(tokenHash)
                .orElseThrow(() -> new InvalidTokenException("Password reset token is invalid or expired"));

        if (token.isUsed() || token.isExpired(now)) {
            throw new InvalidTokenException("Password reset token is invalid or expired");
        }

        String userId = token.getUser().getId();
        int updated = tokenRepository.markUsedIfValid(token.getId(), now);
        if (updated != 1) {
            throw new InvalidTokenException("Password reset token has already been used or expired");
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new InvalidTokenException("Password reset token is invalid"));
        user.changePasswordHash(passwordEncoder.encode(newPassword), now);
        userRepository.save(user);

        // Revoke all existing refresh tokens so compromised sessions cannot continue
        refreshTokenService.revokeAllForUser(userId);
    }
}
