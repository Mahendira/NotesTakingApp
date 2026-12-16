package com.notes.api.service;

import com.notes.api.dto.NoteRequest;
import com.notes.api.dto.NoteResponse;
import com.notes.api.event.NoteCreatedEvent;
import com.notes.api.event.NoteDeletedEvent;
import com.notes.api.event.NoteUpdatedEvent;
import com.notes.api.exception.ForbiddenException;
import com.notes.api.exception.ResourceNotFoundException;
import com.notes.api.model.Note;
import com.notes.api.model.User;
import com.notes.api.repository.NoteRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Service
public class NoteService {

    private final NoteRepository noteRepository;
    private final UserService userService;
    private final ApplicationEventPublisher eventPublisher;

    public NoteService(
            NoteRepository noteRepository,
            UserService userService,
            ApplicationEventPublisher eventPublisher
    ) {
        this.noteRepository = noteRepository;
        this.userService = userService;
        this.eventPublisher = eventPublisher;
    }

    @Transactional
    public NoteResponse createNote(String username, NoteRequest request) {
        User user = userService.getByUsername(username);
        Note saved = noteRepository.save(new Note(
                request.title() != null ? request.title().trim() : null,
                request.text().trim(),
                user
        ));
        eventPublisher.publishEvent(new NoteCreatedEvent(saved.getId(), user.getId(), user.getUsername(), Instant.now()));
        return NoteResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public List<NoteResponse> getNotes(String username) {
        User user = userService.getByUsername(username);
        return noteRepository.findByUserOrderByUpdatedAtDesc(user)
                .stream()
                .map(NoteResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public NoteResponse getNoteById(String username, Long id) {
        return NoteResponse.from(getOwnedNote(username, id));
    }

    @Transactional
    public NoteResponse updateNote(String username, Long id, NoteRequest request) {
        Note note = getOwnedNote(username, id);
        if (request.title() != null) {
            note.setTitle(request.title().trim());
        }
        note.setText(request.text().trim());
        Note saved = noteRepository.save(note);
        eventPublisher.publishEvent(new NoteUpdatedEvent(
                saved.getId(), saved.getUser().getId(), saved.getUser().getUsername(), Instant.now()));
        return NoteResponse.from(saved);
    }

    @Transactional
    public void deleteNote(String username, Long id) {
        Note note = getOwnedNote(username, id);
        Long noteId = note.getId();
        Long userId = note.getUser().getId();
        String owner = note.getUser().getUsername();
        noteRepository.delete(note);
        eventPublisher.publishEvent(new NoteDeletedEvent(noteId, userId, owner, Instant.now()));
    }

    private Note getOwnedNote(String username, Long id) {
        User user = userService.getByUsername(username);
        Note note = noteRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Note not found: " + id));
        if (!note.getUser().getId().equals(user.getId())) {
            throw new ForbiddenException("You do not have access to this note");
        }
        return note;
    }
}
