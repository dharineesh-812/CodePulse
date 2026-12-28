package com.codepulse.core.integration.auth;

public record AuthUserIdentity(
        String userId,
        String name,
        String email,
        String role,
        boolean emailVerified,
        String accountStatus
) {
}
