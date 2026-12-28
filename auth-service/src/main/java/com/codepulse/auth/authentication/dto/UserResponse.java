package com.codepulse.auth.authentication.dto;

import com.codepulse.auth.user.entity.AccountStatus;
import com.codepulse.auth.user.entity.User;
import com.codepulse.auth.user.entity.UserRole;

public record UserResponse(
        String id,
        String name,
        String email,
        UserRole role,
        boolean emailVerified,
        AccountStatus accountStatus
) {
    public static UserResponse from(User user) {
        return new UserResponse(
                user.getId(),
                user.getName(),
                user.getEmail(),
                user.getRole(),
                user.isEmailVerified(),
                user.getAccountStatus()
        );
    }
}
