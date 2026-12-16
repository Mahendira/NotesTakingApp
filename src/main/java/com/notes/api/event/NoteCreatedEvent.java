package com.notes.api.event;

import java.time.Instant;

public record NoteCreatedEvent(Long noteId, Long userId, String username, Instant occurredAt) {
}
