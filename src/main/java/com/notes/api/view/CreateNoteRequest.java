package com.notes.api.view;

public record CreateNoteRequest(
        Long userId,
        String title,
        String text
) {
}
