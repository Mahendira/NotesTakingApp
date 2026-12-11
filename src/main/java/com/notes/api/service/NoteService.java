package com.notes.api.service;

import com.notes.api.dto.NoteRequest;
import com.notes.api.dto.NoteResponse;
import com.notes.api.exception.ForbiddenException;
import com.notes.api.exception.ResourceNotFoundException;
import com.notes.api.model.Note;
import com.notes.api.model.User;
import com.notes.api.repository.NoteRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class NoteService {

    private final NoteRepository noteRepository;
    private final UserService userService;

    public NoteService(NoteRepository noteRepository, UserService userService) {
        this.noteRepository = noteRepository;
        this.userService = userService;
    }

    @Transactional
    public NoteResponse createNote(String username, NoteRequest request) {
        User user = userService.getByUsername(username);
        Note note = new Note(
                request.title() != null ? request.title().trim() : null,
                request.text().trim(),
                user
        );
        return NoteResponse.from(noteRepository.save(note));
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
        Note note = getOwnedNote(username, id);
        return NoteResponse.from(note);
    }

    @Transactional
    public NoteResponse updateNote(String username, Long id, NoteRequest request) {
        Note note = getOwnedNote(username, id);
        if (request.title() != null) {
            note.setTitle(request.title().trim());
        }
        note.setText(request.text().trim());
        return NoteResponse.from(noteRepository.save(note));
    }

    @Transactional
    public void deleteNote(String username, Long id) {
        Note note = getOwnedNote(username, id);
        noteRepository.delete(note);
    }

    @Transactional(readOnly = true)
    public List<NoteResponse> searchNotes(String username, String text) {
        User user = userService.getByUsername(username);
        return noteRepository.findByUserAndTextContainingIgnoreCase(user, text)
                .stream()
                .map(NoteResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<NoteResponse> getNotesExact(String username, String text) {
        User user = userService.getByUsername(username);
        return noteRepository.findByUserAndText(user, text)
                .stream()
                .map(NoteResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<NoteResponse> getNotesPage(String username, int page, int size) {
        User user = userService.getByUsername(username);
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), 100);
        Page<Note> notePage = noteRepository.findByUser(
                user,
                PageRequest.of(safePage, safeSize, Sort.by(Sort.Direction.DESC, "updatedAt"))
        );
        return notePage.stream().map(NoteResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public List<NoteResponse> getNotesSorted(String username, String direction) {
        User user = userService.getByUsername(username);
        List<Note> notes = "desc".equalsIgnoreCase(direction)
                ? noteRepository.findByUserOrderByTextDesc(user)
                : noteRepository.findByUserOrderByTextAsc(user);
        return notes.stream().map(NoteResponse::from).toList();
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
