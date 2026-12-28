package com.codepulse.auth.security;

import com.codepulse.auth.config.AuthProperties;
import com.codepulse.auth.user.entity.User;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
public class JwtService {

    public record IssuedAccessToken(String tokenValue, Instant issuedAt, Instant expiresAt, long expiresInSeconds) {
    }

    private final JwtEncoder jwtEncoder;
    private final JwtDecoder jwtDecoder;
    private final AuthProperties authProperties;
    private final Clock clock;

    public JwtService(
            JwtEncoder jwtEncoder,
            JwtDecoder jwtDecoder,
            AuthProperties authProperties,
            Clock clock
    ) {
        this.jwtEncoder = jwtEncoder;
        this.jwtDecoder = jwtDecoder;
        this.authProperties = authProperties;
        this.clock = clock;
    }

    public IssuedAccessToken issueAccessToken(User user) {
        Instant now = Instant.now(clock);
        Instant expiresAt = now.plus(authProperties.jwt().accessTokenExpiration());
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .id(UUID.randomUUID().toString())
                .issuer(authProperties.jwt().issuer())
                .audience(List.of(authProperties.jwt().audience()))
                .subject(user.getId())
                .issuedAt(now)
                .expiresAt(expiresAt)
                .claim("role", user.getRole().name())
                .build();

        JwsHeader header = JwsHeader.with(SignatureAlgorithm.RS256).build();
        String encoded = jwtEncoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
        long expiresIn = authProperties.jwt().accessTokenExpiration().toSeconds();
        return new IssuedAccessToken(encoded, now, expiresAt, expiresIn);
    }

    public Jwt decode(String token) {
        return jwtDecoder.decode(token);
    }
}
