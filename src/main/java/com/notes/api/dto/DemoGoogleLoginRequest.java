package com.notes.api.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public record DemoGoogleLoginRequest(
        @NotBlank(message = "Gmail address is required")
        @Email(message = "Valid email address is required")
        String email,

        String fullName,

        String googleSub
) {
}
