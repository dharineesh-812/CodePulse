package com.codepulse.auth.authentication.dto;

public record RegisterResponse(
        String message,
        UserResponse user
) {
}
