package com.codepulse.core.mentorship.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.Locale;

public record MentorRequestCreateDto(
        @NotBlank(message = "Mentor email is required")
        @Email(message = "Must be a valid email address")
        @Size(max = 255, message = "Email must not exceed 255 characters")
        String mentorEmail
) {
    public MentorRequestCreateDto {
        mentorEmail = mentorEmail == null ? null : mentorEmail.trim().toLowerCase(Locale.ROOT);
    }
}
