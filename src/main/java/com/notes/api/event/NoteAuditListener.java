package com.notes.api.event;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

@Component
public class NoteAuditListener {

    private static final Logger log = LoggerFactory.getLogger(NoteAuditListener.class);
    private final List<String> auditLog = new CopyOnWriteArrayList<>();

    @EventListener
    public void onNoteCreated(NoteCreatedEvent event) {
        String entry = "NOTE_CREATED noteId=" + event.noteId() + " user=" + event.username();
        log.info(entry);
        auditLog.add(entry);
    }

    @EventListener
    public void onNoteUpdated(NoteUpdatedEvent event) {
        String entry = "NOTE_UPDATED noteId=" + event.noteId() + " user=" + event.username();
        log.info(entry);
        auditLog.add(entry);
    }

    @EventListener
    public void onNoteDeleted(NoteDeletedEvent event) {
        String entry = "NOTE_DELETED noteId=" + event.noteId() + " user=" + event.username();
        log.info(entry);
        auditLog.add(entry);
    }

    public List<String> getAuditLog() {
        return Collections.unmodifiableList(auditLog);
    }

    public void clear() {
        auditLog.clear();
    }
}
