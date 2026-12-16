package com.notes.api.service;

import com.notes.api.dto.NoteRequest;
import com.notes.api.dto.NoteResponse;
import com.notes.api.model.Note;
import com.notes.api.model.User;
import com.notes.api.repository.NoteRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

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
        return NoteResponse.from(getOwnedNote(username, id));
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

    private Note getOwnedNote(String username, Long id) {
        User user = userService.getByUsername(username);
        Note note = noteRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Note not found: " + id));
        if (!note.getUser().getId().equals(user.getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You do not have access to this note");
        }
        return note;
    }
}
