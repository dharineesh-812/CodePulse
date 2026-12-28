package com.codepulse.core;

import com.codepulse.core.config.CoreProperties;
import com.codepulse.core.security.RsaPublicKeyProvider;
import com.nimbusds.jose.jwk.JWK;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.source.ImmutableJWKSet;
import com.nimbusds.jose.proc.SecurityContext;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.List;
import java.util.UUID;

@TestConfiguration
public class TestRsaJwtConfig {

    @Bean
    public KeyPair testRsaKeyPair() throws Exception {
        KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
        generator.initialize(2048);
        return generator.generateKeyPair();
    }

    @Bean
    @Primary
    public RsaPublicKeyProvider testRsaPublicKeyProvider(KeyPair keyPair) throws Exception {
        String pem = "-----BEGIN PUBLIC KEY-----\n"
                + Base64.getMimeEncoder(64, "\n".getBytes(StandardCharsets.UTF_8))
                .encodeToString(keyPair.getPublic().getEncoded())
                + "\n-----END PUBLIC KEY-----\n";
        Path tempKey = Files.createTempFile("codepulse-test-pub-", ".pem");
        tempKey.toFile().deleteOnExit();
        Files.writeString(tempKey, pem, StandardCharsets.UTF_8);

        CoreProperties tempProps = new CoreProperties(
                "http://localhost:5173",
                List.of("http://localhost:5173"),
                new CoreProperties.AuthServiceClientProperties(
                        "http://auth-service.test",
                        "test-internal-service-key",
                        Duration.ofSeconds(1),
                        Duration.ofSeconds(1),
                        0,
                        Duration.ZERO
                ),
                new CoreProperties.JwtProperties("codepulse-auth", "codepulse-api", tempKey.toString())
        );
        return new RsaPublicKeyProvider(tempProps);
    }

    @Bean
    public JwtEncoder testJwtEncoder(KeyPair keyPair) {
        return createEncoder((RSAPublicKey) keyPair.getPublic(), (RSAPrivateKey) keyPair.getPrivate());
    }

    public static JwtEncoder createEncoder(RSAPublicKey pub, RSAPrivateKey priv) {
        JWK jwk = new RSAKey.Builder(pub).privateKey(priv).keyID("test-kid").build();
        return new NimbusJwtEncoder(new ImmutableJWKSet<SecurityContext>(new JWKSet(jwk)));
    }

    public static String mintToken(
            JwtEncoder encoder,
            String subject,
            String role,
            String issuer,
            String audience,
            Instant issuedAt,
            Instant expiresAt
    ) {
        JwtClaimsSet.Builder builder = JwtClaimsSet.builder()
                .id(UUID.randomUUID().toString())
                .issuer(issuer)
                .audience(List.of(audience))
                .issuedAt(issuedAt)
                .expiresAt(expiresAt);
        if (subject != null) {
            builder.subject(subject);
        }
        if (role != null) {
            builder.claim("role", role);
        }
        return encoder.encode(JwtEncoderParameters.from(
                JwsHeader.with(SignatureAlgorithm.RS256).build(),
                builder.build()
        )).getTokenValue();
    }
}
