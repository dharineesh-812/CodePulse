package com.codepulse.auth.verification;

import com.codepulse.auth.config.AuthProperties;
import com.codepulse.auth.exception.InvalidTokenException;
import com.codepulse.auth.token.TokenHashUtil;
import com.codepulse.auth.user.entity.User;
import com.codepulse.auth.user.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.Locale;

@Service
public class VerificationService {

    private final EmailVerificationTokenRepository tokenRepository;
    private final UserRepository userRepository;
    private final VerificationMailService mailService;
    private final AuthProperties authProperties;
    private final Clock clock;

    public VerificationService(
            EmailVerificationTokenRepository tokenRepository,
            UserRepository userRepository,
            VerificationMailService mailService,
            AuthProperties authProperties,
            Clock clock
    ) {
        this.tokenRepository = tokenRepository;
        this.userRepository = userRepository;
        this.mailService = mailService;
        this.authProperties = authProperties;
        this.clock = clock;
    }

    @Transactional
    public String issueVerificationToken(User user) {
        Instant now = Instant.now(clock);
        tokenRepository.invalidateUnusedByUserId(user.getId(), now);

        String rawToken = TokenHashUtil.generateRawToken();
        String tokenHash = TokenHashUtil.sha256Hex(rawToken);
        Instant expiresAt = now.plus(authProperties.verification().tokenExpiration());
        tokenRepository.save(new EmailVerificationToken(user, tokenHash, expiresAt, now));

        mailService.sendVerificationEmail(user.getEmail(), user.getName(), rawToken);
        return rawToken;
    }

    @Transactional
    public void verifyEmail(String rawToken) {
        if (rawToken == null || rawToken.isBlank()) {
            throw new InvalidTokenException("Verification token is invalid or expired");
        }
        Instant now = Instant.now(clock);
        String tokenHash = TokenHashUtil.sha256Hex(rawToken);
        EmailVerificationToken token = tokenRepository.findByTokenHashWithUser(tokenHash)
                .orElseThrow(() -> new InvalidTokenException("Verification token is invalid or expired"));

        if (token.isUsed() || token.isExpired(now)) {
            throw new InvalidTokenException("Verification token is invalid or expired");
        }

        String userId = token.getUser().getId();
        int updated = tokenRepository.markUsedIfValid(token.getId(), now);
        if (updated != 1) {
            throw new InvalidTokenException("Verification token has already been used or expired");
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new InvalidTokenException("Verification token is invalid"));
        user.markEmailVerified(now);
        userRepository.save(user);
    }

    @Transactional
    public void resendIfUnverified(String rawEmail) {
        if (rawEmail == null || rawEmail.isBlank()) {
            return;
        }
        String normalizedEmail = rawEmail.trim().toLowerCase(Locale.ROOT);
        userRepository.findByEmail(normalizedEmail)
                .filter(user -> !user.isEmailVerified())
                .ifPresent(this::issueVerificationToken);
    }
}
