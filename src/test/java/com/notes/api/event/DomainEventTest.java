package com.notes.api.event;

import com.notes.api.dto.NoteRequest;
import com.notes.api.dto.NoteResponse;
import com.notes.api.dto.RegisterRequest;
import com.notes.api.service.NoteService;
import com.notes.api.service.UserService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
class DomainEventTest {

    @Autowired
    private UserService userService;

    @Autowired
    private NoteService noteService;

    @Autowired
    private NoteAuditListener auditListener;

    @Test
    void publishesInProcessDomainEventsForNoteLifecycle() {
        auditListener.clear();
        userService.register(new RegisterRequest("event_user", "event_user@example.com", "EventPass123!"));

        NoteResponse created = noteService.createNote("event_user", new NoteRequest("Event Note", "Initial text"));
        noteService.updateNote("event_user", created.id(), new NoteRequest("Event Note", "Updated text"));
        noteService.deleteNote("event_user", created.id());

        assertThat(auditListener.getAuditLog())
                .containsExactly(
                        "NOTE_CREATED noteId=" + created.id() + " user=event_user",
                        "NOTE_UPDATED noteId=" + created.id() + " user=event_user",
                        "NOTE_DELETED noteId=" + created.id() + " user=event_user"
                );
    }
}
