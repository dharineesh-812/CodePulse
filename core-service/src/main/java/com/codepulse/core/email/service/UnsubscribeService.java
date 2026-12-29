package com.codepulse.core.email.service;

import com.codepulse.core.config.CoreProperties;
import com.codepulse.core.email.entity.UnsubscribeToken;
import com.codepulse.core.email.repository.UnsubscribeTokenRepository;
import com.codepulse.core.exception.BadRequestException;
import com.codepulse.core.integration.common.QuestionPlatform;
import com.codepulse.core.student.StudentProfile;
import com.codepulse.core.student.StudentProfileRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;

@Service
public class UnsubscribeService {

    public record UnsubscribeInfoDto(String platform, boolean alreadyUnsubscribed, boolean valid) {
    }

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();
    private static final Base64.Encoder URL_ENCODER = Base64.getUrlEncoder().withoutPadding();
    private static final HexFormat HEX = HexFormat.of();

    private final UnsubscribeTokenRepository tokenRepository;
    private final StudentProfileRepository studentRepository;
    private final CoreProperties coreProperties;
    private final Clock clock;

    public UnsubscribeService(
            UnsubscribeTokenRepository tokenRepository,
            StudentProfileRepository studentRepository,
            CoreProperties coreProperties,
            Clock clock
    ) {
        this.tokenRepository = tokenRepository;
        this.studentRepository = studentRepository;
        this.coreProperties = coreProperties;
        this.clock = clock;
    }

    @Transactional
    public String issueUnsubscribeUrl(StudentProfile student, QuestionPlatform platform) {
        byte[] bytes = new byte[32];
        SECURE_RANDOM.nextBytes(bytes);
        String rawToken = URL_ENCODER.encodeToString(bytes);
        String hash = sha256Hex(rawToken);
        tokenRepository.save(new UnsubscribeToken(student, platform, hash, Instant.now(clock)));

        String base = coreProperties.frontendUrl() == null ? "http://localhost:5173" : coreProperties.frontendUrl();
        if (base.endsWith("/")) base = base.substring(0, base.length() - 1);
        return base + "/unsubscribe?token=" + URLEncoder.encode(rawToken, StandardCharsets.UTF_8);
    }

    @Transactional(readOnly = true)
    public UnsubscribeInfoDto inspectToken(String rawToken) {
        UnsubscribeToken token = loadToken(rawToken);
        StudentProfile student = token.getStudent();
        boolean disabled = token.getPlatform() == QuestionPlatform.LEETCODE
                ? !student.isLeetcodeEmailEnabled()
                : !student.isGfgEmailEnabled();
        return new UnsubscribeInfoDto(token.getPlatform().name(), disabled, true);
    }

    @Transactional
    public UnsubscribeInfoDto confirmUnsubscribe(String rawToken) {
        UnsubscribeToken token = loadToken(rawToken);
        StudentProfile student = token.getStudent();
        Instant now = Instant.now(clock);

        if (token.getPlatform() == QuestionPlatform.LEETCODE) {
            student.updatePreferences(false, null, now);
        } else {
            student.updatePreferences(null, false, now);
        }
        token.markUsed(now);
        studentRepository.save(student);
        tokenRepository.save(token);
        return new UnsubscribeInfoDto(token.getPlatform().name(), true, true);
    }

    private UnsubscribeToken loadToken(String rawToken) {
        if (rawToken == null || rawToken.isBlank()) {
            throw new BadRequestException("Unsubscribe token is missing or invalid");
        }
        return tokenRepository.findByTokenHashWithStudent(sha256Hex(rawToken.trim()))
                .orElseThrow(() -> new BadRequestException("Unsubscribe token is missing or invalid"));
    }

    private String sha256Hex(String raw) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HEX.formatHex(digest.digest(raw.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 unavailable", ex);
        }
    }
}
