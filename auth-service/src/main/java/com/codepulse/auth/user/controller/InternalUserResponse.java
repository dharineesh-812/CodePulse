package com.codepulse.auth.user.controller;

import com.codepulse.auth.user.entity.AccountStatus;
import com.codepulse.auth.user.entity.User;
import com.codepulse.auth.user.entity.UserRole;

public record InternalUserResponse(
        String userId,
        String name,
        String email,
        UserRole role,
        boolean emailVerified,
        AccountStatus accountStatus
) {
    public static InternalUserResponse from(User user) {
        return new InternalUserResponse(
                user.getId(),
                user.getName(),
                user.getEmail(),
                user.getRole(),
                user.isEmailVerified(),
                user.getAccountStatus()
        );
    }
}
