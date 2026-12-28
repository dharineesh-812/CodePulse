package com.codepulse.auth.user.controller;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

import java.util.Locale;

public record MentorLookupRequest(
        @NotBlank(message = "Email is required")
        @Email(message = "Must be a valid email address")
        String email
) {
    public MentorLookupRequest {
        email = email == null ? null : email.trim().toLowerCase(Locale.ROOT);
    }
}
