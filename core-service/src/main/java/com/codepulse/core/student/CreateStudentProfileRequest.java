package com.codepulse.core.student;

import com.fasterxml.jackson.annotation.JsonAnySetter;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public class CreateStudentProfileRequest {

    @NotBlank(message = "LeetCode username is required")
    @Pattern(
            regexp = "^[A-Za-z0-9_-]{3,40}$",
            message = "LeetCode username must be 3-40 characters using letters, digits, underscores, or hyphens"
    )
    private String leetcodeUsername;

    private Boolean leetcodeEmailEnabled;
    private Boolean gfgEmailEnabled;

    public String getLeetcodeUsername() {
        return leetcodeUsername;
    }

    public void setLeetcodeUsername(String leetcodeUsername) {
        this.leetcodeUsername = leetcodeUsername == null ? null : leetcodeUsername.trim();
    }

    public Boolean getLeetcodeEmailEnabled() {
        return leetcodeEmailEnabled;
    }

    public void setLeetcodeEmailEnabled(Boolean leetcodeEmailEnabled) {
        this.leetcodeEmailEnabled = leetcodeEmailEnabled;
    }

    public Boolean getGfgEmailEnabled() {
        return gfgEmailEnabled;
    }

    public void setGfgEmailEnabled(Boolean gfgEmailEnabled) {
        this.gfgEmailEnabled = gfgEmailEnabled;
    }

    @JsonAnySetter
    public void rejectUnknownField(String name, Object value) {
        throw new IllegalArgumentException("Field '" + name + "' is not allowed");
    }
}
