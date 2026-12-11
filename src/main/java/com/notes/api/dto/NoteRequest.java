package com.notes.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record NoteRequest(
        @Size(max = 200, message = "Title must be at most 200 characters")
        String title,

        @NotBlank(message = "Note text is required")
        String text
) {
}
