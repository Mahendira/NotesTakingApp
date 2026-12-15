package com.notes.api.service;

import com.notes.api.model.Note;
import com.notes.api.view.CreateNoteRequest;
import com.notes.api.view.NoteView;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

@Service
public class NoteService {

    private final Map<Long, Note> notes = new ConcurrentHashMap<>();
    private final AtomicLong idGenerator = new AtomicLong(1);

    public NoteView createNote(CreateNoteRequest request) {
        Long id = idGenerator.getAndIncrement();
        Note note = new Note(id, request.userId(), request.title(), request.text());
        notes.put(id, note);
        return NoteView.from(note);
    }

    public List<NoteView> getAllNotes() {
        return notes.values().stream()
                .map(NoteView::from)
                .toList();
    }

    public Optional<NoteView> getNoteById(Long id) {
        return Optional.ofNullable(notes.get(id)).map(NoteView::from);
    }

    public Optional<NoteView> updateNote(Long id, CreateNoteRequest request) {
        Note existing = notes.get(id);
        if (existing == null) {
            return Optional.empty();
        }
        if (request.title() != null) {
            existing.setTitle(request.title());
        }
        if (request.text() != null) {
            existing.setText(request.text());
        }
        return Optional.of(NoteView.from(existing));
    }

    public boolean deleteNote(Long id) {
        return notes.remove(id) != null;
    }
}
