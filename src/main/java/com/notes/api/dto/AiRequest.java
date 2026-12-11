package com.notes.api.dto;

import jakarta.validation.constraints.NotBlank;

public record AiRequest(
        @NotBlank(message = "Text to summarize is required")
        String text
) {
}
