package com.notes.api.event;

import java.time.Instant;

public record NoteDeletedEvent(Long noteId, Long userId, String username, Instant occurredAt) {
}
