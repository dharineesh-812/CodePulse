package com.codepulse.auth.token;

import com.codepulse.auth.config.AuthProperties;
import com.codepulse.auth.exception.AccountDisabledException;
import com.codepulse.auth.exception.InvalidTokenException;
import com.codepulse.auth.user.entity.AccountStatus;
import com.codepulse.auth.user.entity.User;
import com.codepulse.auth.user.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;

@Service
public class RefreshTokenService {

    public record IssuedRefreshToken(String rawToken, Instant expiresAt) {
    }

    public record RotationResult(User user, IssuedRefreshToken newRefreshToken) {
    }

    private final RefreshTokenRepository refreshTokenRepository;
    private final UserRepository userRepository;
    private final AuthProperties authProperties;
    private final Clock clock;

    public RefreshTokenService(
            RefreshTokenRepository refreshTokenRepository,
            UserRepository userRepository,
            AuthProperties authProperties,
            Clock clock
    ) {
        this.refreshTokenRepository = refreshTokenRepository;
        this.userRepository = userRepository;
        this.authProperties = authProperties;
        this.clock = clock;
    }

    @Transactional
    public IssuedRefreshToken issue(User user) {
        Instant now = Instant.now(clock);
        Instant expiresAt = now.plus(authProperties.jwt().refreshTokenExpiration());
        String rawToken = TokenHashUtil.generateRawToken();
        String tokenHash = TokenHashUtil.sha256Hex(rawToken);
        refreshTokenRepository.save(new RefreshToken(user, tokenHash, expiresAt, now));
        return new IssuedRefreshToken(rawToken, expiresAt);
    }

    @Transactional
    public RotationResult rotate(String rawToken) {
        if (rawToken == null || rawToken.isBlank()) {
            throw new InvalidTokenException("Refresh token is missing or invalid");
        }
        Instant now = Instant.now(clock);
        String tokenHash = TokenHashUtil.sha256Hex(rawToken);

        RefreshToken existing = refreshTokenRepository.findByTokenHashForUpdate(tokenHash)
                .orElseThrow(() -> new InvalidTokenException("Refresh token is missing or invalid"));

        if (existing.isRevoked() || existing.isExpired(now)) {
            throw new InvalidTokenException("Refresh token is expired or revoked");
        }

        String userId = existing.getUser().getId();
        int updated = refreshTokenRepository.revokeActiveToken(existing.getId(), now);
        if (updated != 1) {
            throw new InvalidTokenException("Refresh token has already been used or revoked");
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new InvalidTokenException("Refresh token is invalid"));
        validateAccountAllowed(user);

        IssuedRefreshToken next = issue(user);
        return new RotationResult(user, next);
    }

    @Transactional
    public void revokeIfPresent(String rawToken) {
        if (rawToken == null || rawToken.isBlank()) {
            return;
        }
        Instant now = Instant.now(clock);
        String tokenHash = TokenHashUtil.sha256Hex(rawToken);
        refreshTokenRepository.findByTokenHash(tokenHash).ifPresent(token -> {
            if (!token.isRevoked()) {
                token.revoke(now);
                refreshTokenRepository.save(token);
            }
        });
    }

    @Transactional
    public int revokeAllForUser(String userId) {
        return refreshTokenRepository.revokeAllActiveByUserId(userId, Instant.now(clock));
    }

    private void validateAccountAllowed(User user) {
        if (user.getAccountStatus() == AccountStatus.SUSPENDED
                || user.getAccountStatus() == AccountStatus.DISABLED) {
            throw new AccountDisabledException("Account is not permitted to sign in");
        }
    }
}
