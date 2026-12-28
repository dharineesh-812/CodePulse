package com.codepulse.auth.security;

import com.codepulse.auth.config.AuthProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.GeneralSecurityException;
import java.security.KeyFactory;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.X509EncodedKeySpec;
import java.util.Base64;

@Component
public class RsaKeyProvider {

    private static final Logger log = LoggerFactory.getLogger(RsaKeyProvider.class);

    private final RSAPrivateKey privateKey;
    private final RSAPublicKey publicKey;

    public RsaKeyProvider(AuthProperties authProperties) {
        AuthProperties.JwtProperties jwt = authProperties.jwt();
        boolean hasPrivate = jwt.privateKeyPath() != null && !jwt.privateKeyPath().isBlank();
        boolean hasPublic = jwt.publicKeyPath() != null && !jwt.publicKeyPath().isBlank();

        if (hasPrivate && hasPublic) {
            this.privateKey = loadPrivateKey(Path.of(jwt.privateKeyPath()));
            this.publicKey = loadPublicKey(Path.of(jwt.publicKeyPath()));
            log.info("Loaded RSA JWT keypair from configured paths");
        } else if (!hasPrivate && !hasPublic && jwt.generateEphemeralIfMissing()) {
            KeyPair pair = generateEphemeralKeyPair();
            this.privateKey = (RSAPrivateKey) pair.getPrivate();
            this.publicKey = (RSAPublicKey) pair.getPublic();
            log.warn("Generated ephemeral in-memory RSA JWT keypair (for dev/test only; do NOT use in production)");
        } else {
            throw new IllegalStateException(
                    "JWT RSA key paths (JWT_PRIVATE_KEY_PATH and JWT_PUBLIC_KEY_PATH) must both be configured"
            );
        }
    }

    public RSAPrivateKey getPrivateKey() {
        return privateKey;
    }

    public RSAPublicKey getPublicKey() {
        return publicKey;
    }

    private KeyPair generateEphemeralKeyPair() {
        try {
            KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
            generator.initialize(2048);
            return generator.generateKeyPair();
        } catch (GeneralSecurityException ex) {
            throw new IllegalStateException("Failed to generate ephemeral RSA keypair", ex);
        }
    }

    private RSAPrivateKey loadPrivateKey(Path path) {
        try {
            String pem = Files.readString(path, StandardCharsets.UTF_8);
            String stripped = stripPem(pem, "PRIVATE KEY");
            byte[] decoded = Base64.getDecoder().decode(stripped);
            PKCS8EncodedKeySpec spec = new PKCS8EncodedKeySpec(decoded);
            return (RSAPrivateKey) KeyFactory.getInstance("RSA").generatePrivate(spec);
        } catch (IOException | GeneralSecurityException | IllegalArgumentException ex) {
            throw new IllegalStateException("Failed to load RSA PKCS#8 private key from " + path, ex);
        }
    }

    private RSAPublicKey loadPublicKey(Path path) {
        try {
            String pem = Files.readString(path, StandardCharsets.UTF_8);
            String stripped = stripPem(pem, "PUBLIC KEY");
            byte[] decoded = Base64.getDecoder().decode(stripped);
            X509EncodedKeySpec spec = new X509EncodedKeySpec(decoded);
            return (RSAPublicKey) KeyFactory.getInstance("RSA").generatePublic(spec);
        } catch (IOException | GeneralSecurityException | IllegalArgumentException ex) {
            throw new IllegalStateException("Failed to load RSA X.509 public key from " + path, ex);
        }
    }

    private String stripPem(String pem, String label) {
        return pem
                .replace("-----BEGIN " + label + "-----", "")
                .replace("-----END " + label + "-----", "")
                .replaceAll("\\s+", "");
    }
}
