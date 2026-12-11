package com.notes.api.dto;

import com.notes.api.model.Note;

import java.time.Instant;

public record NoteResponse(
        Long id,
        String title,
        String text,
        Instant createdAt,
        Instant updatedAt
) {
    public static NoteResponse from(Note note) {
        return new NoteResponse(
                note.getId(),
                note.getTitle(),
                note.getText(),
                note.getCreatedAt(),
                note.getUpdatedAt()
        );
    }
}
