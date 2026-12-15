package com.notes.api.view;

import com.notes.api.model.Note;

import java.time.Instant;

public record NoteView(
        Long id,
        Long userId,
        String title,
        String text,
        Instant createdAt,
        Instant updatedAt
) {
    public static NoteView from(Note note) {
        return new NoteView(
                note.getId(),
                note.getUserId(),
                note.getTitle(),
                note.getText(),
                note.getCreatedAt(),
                note.getUpdatedAt()
        );
    }
}
