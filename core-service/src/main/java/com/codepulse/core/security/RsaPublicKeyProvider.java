package com.codepulse.core.security;

import com.codepulse.core.config.CoreProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.GeneralSecurityException;
import java.security.KeyFactory;
import java.security.interfaces.RSAPublicKey;
import java.security.spec.X509EncodedKeySpec;
import java.util.Base64;

/**
 * Loads ONLY the RSA X.509 public key used to verify JWTs issued by auth-service.
 * core-service never possesses the private signing key.
 */
public class RsaPublicKeyProvider {

    private static final Logger log = LoggerFactory.getLogger(RsaPublicKeyProvider.class);
    private final RSAPublicKey publicKey;

    public RsaPublicKeyProvider(CoreProperties properties) {
        String pathValue = properties.jwt().publicKeyPath();
        if (pathValue == null || pathValue.isBlank()) {
            throw new IllegalStateException("JWT_PUBLIC_KEY_PATH must be configured for core-service");
        }
        this.publicKey = loadPublicKey(Path.of(pathValue));
        log.info("Loaded RSA JWT public key for token verification");
    }

    public RSAPublicKey getPublicKey() {
        return publicKey;
    }

    private RSAPublicKey loadPublicKey(Path path) {
        try {
            String pem = Files.readString(path, StandardCharsets.UTF_8);
            String stripped = pem
                    .replace("-----BEGIN PUBLIC KEY-----", "")
                    .replace("-----END PUBLIC KEY-----", "")
                    .replaceAll("\\s+", "");
            byte[] decoded = Base64.getDecoder().decode(stripped);
            X509EncodedKeySpec spec = new X509EncodedKeySpec(decoded);
            return (RSAPublicKey) KeyFactory.getInstance("RSA").generatePublic(spec);
        } catch (IOException | GeneralSecurityException | IllegalArgumentException ex) {
            throw new IllegalStateException("Failed to load RSA X.509 public key from " + path, ex);
        }
    }
}
