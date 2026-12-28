package com.codepulse.auth.security;

import com.codepulse.auth.config.AuthProperties;
import com.codepulse.auth.user.entity.AccountStatus;
import com.codepulse.auth.user.entity.User;
import com.codepulse.auth.user.entity.UserRole;
import com.nimbusds.jose.jwk.JWK;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.source.ImmutableJWKSet;
import com.nimbusds.jose.proc.SecurityContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimValidator;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.oauth2.jwt.JwtIssuerValidator;
import org.springframework.security.oauth2.jwt.JwtTimestampValidator;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;

import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JwtServiceTest {

    private RSAPrivateKey privateKey;
    private RSAPublicKey publicKey;
    private AuthProperties authProperties;
    private JwtEncoder encoder;
    private JwtDecoder decoder;
    private User sampleUser;

    @BeforeEach
    void setUp() throws Exception {
        KeyPair pair = generateRsaKeyPair();
        privateKey = (RSAPrivateKey) pair.getPrivate();
        publicKey = (RSAPublicKey) pair.getPublic();
        authProperties = buildProperties("codepulse-auth", "codepulse-api", Duration.ofMinutes(15));
        encoder = buildEncoder(publicKey, privateKey);
        decoder = buildDecoder(publicKey, "codepulse-auth", "codepulse-api");
        sampleUser = new User(
                "Alice Student",
                "alice@example.com",
                "$2a$10$hash",
                UserRole.STUDENT,
                true,
                AccountStatus.ACTIVE,
                Instant.now()
        );
    }

    @Test
    void generatesAndValidatesExpectedJwtClaims() {
        Clock clock = Clock.systemUTC();
        JwtService jwtService = new JwtService(encoder, decoder, authProperties, clock);

        JwtService.IssuedAccessToken issued = jwtService.issueAccessToken(sampleUser);
        Jwt decoded = jwtService.decode(issued.tokenValue());

        assertEquals(sampleUser.getId(), decoded.getSubject());
        assertEquals("STUDENT", decoded.getClaimAsString("role"));
        assertEquals("codepulse-auth", decoded.getClaimAsString("iss"));
        assertTrue(decoded.getAudience().contains("codepulse-api"));
        assertNotNull(decoded.getId());
        assertNotNull(decoded.getIssuedAt());
        assertNotNull(decoded.getExpiresAt());
        assertEquals(900L, issued.expiresInSeconds());
    }

    @Test
    void rejectsExpiredJwt() {
        Instant past = Instant.now().minus(Duration.ofHours(1));
        Clock pastClock = Clock.fixed(past, ZoneOffset.UTC);
        JwtService pastJwtService = new JwtService(encoder, decoder, authProperties, pastClock);

        JwtService.IssuedAccessToken expiredToken = pastJwtService.issueAccessToken(sampleUser);

        assertThrows(JwtException.class, () -> decoder.decode(expiredToken.tokenValue()));
    }

    @Test
    void rejectsJwtSignedWithDifferentRsaKey() throws Exception {
        KeyPair otherPair = generateRsaKeyPair();
        JwtEncoder attackerEncoder = buildEncoder(
                (RSAPublicKey) otherPair.getPublic(),
                (RSAPrivateKey) otherPair.getPrivate()
        );
        JwtService attackerJwtService = new JwtService(attackerEncoder, decoder, authProperties, Clock.systemUTC());

        JwtService.IssuedAccessToken forgedToken = attackerJwtService.issueAccessToken(sampleUser);

        assertThrows(JwtException.class, () -> decoder.decode(forgedToken.tokenValue()));
    }

    @Test
    void rejectsJwtWithWrongIssuerOrAudience() {
        AuthProperties badIssuerProps = buildProperties("evil-issuer", "codepulse-api", Duration.ofMinutes(15));
        JwtService badIssuerService = new JwtService(encoder, decoder, badIssuerProps, Clock.systemUTC());
        String badIssuerToken = badIssuerService.issueAccessToken(sampleUser).tokenValue();
        assertThrows(JwtException.class, () -> decoder.decode(badIssuerToken));

        AuthProperties badAudienceProps = buildProperties("codepulse-auth", "wrong-api", Duration.ofMinutes(15));
        JwtService badAudienceService = new JwtService(encoder, decoder, badAudienceProps, Clock.systemUTC());
        String badAudienceToken = badAudienceService.issueAccessToken(sampleUser).tokenValue();
        assertThrows(JwtException.class, () -> decoder.decode(badAudienceToken));
    }

    private KeyPair generateRsaKeyPair() throws Exception {
        KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
        generator.initialize(2048);
        return generator.generateKeyPair();
    }

    private JwtEncoder buildEncoder(RSAPublicKey pub, RSAPrivateKey priv) {
        JWK jwk = new RSAKey.Builder(pub).privateKey(priv).keyID("test-kid").build();
        return new NimbusJwtEncoder(new ImmutableJWKSet<SecurityContext>(new JWKSet(jwk)));
    }

    private JwtDecoder buildDecoder(RSAPublicKey pub, String issuer, String audience) {
        NimbusJwtDecoder dec = NimbusJwtDecoder.withPublicKey(pub).build();
        dec.setJwtValidator(new DelegatingOAuth2TokenValidator<>(
                new JwtTimestampValidator(Duration.ZERO),
                new JwtIssuerValidator(issuer),
                new JwtClaimValidator<>("aud", aud -> aud instanceof List<?> list && list.contains(audience))
        ));
        return dec;
    }

    private AuthProperties buildProperties(String issuer, String audience, Duration accessExpiry) {
        return new AuthProperties(
                false,
                "no-reply@codepulse.local",
                "http://localhost:5173",
                List.of("http://localhost:5173"),
                false,
                true,
                "test-internal-service-key",
                new AuthProperties.CookieProperties("cp_refresh_token", "XSRF-TOKEN", false, "Lax", "/api/auth"),
                new AuthProperties.JwtProperties(issuer, audience, accessExpiry, Duration.ofDays(7), "", "", true),
                new AuthProperties.VerificationProperties(Duration.ofHours(24), Duration.ofHours(1)),
                new AuthProperties.RateLimitProperties(5, Duration.ofMinutes(15)),
                new AuthProperties.DevSeedProperties(false, "", "", "", "")
        );
    }
}
