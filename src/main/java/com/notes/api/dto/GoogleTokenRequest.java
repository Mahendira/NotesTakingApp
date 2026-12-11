package com.notes.api.dto;

import jakarta.validation.constraints.NotBlank;

public record GoogleTokenRequest(
        @NotBlank(message = "Google ID token is required")
        String idToken
) {
}
