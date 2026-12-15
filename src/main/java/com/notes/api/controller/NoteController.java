package com.notes.api.controller;

import com.notes.api.service.NoteService;
import com.notes.api.view.ApiResponseView;
import com.notes.api.view.CreateNoteRequest;
import com.notes.api.view.NoteView;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/notes")
public class NoteController {

    private final NoteService noteService;

    public NoteController(NoteService noteService) {
        this.noteService = noteService;
    }

    @PostMapping
    public ResponseEntity<ApiResponseView<NoteView>> createNote(@RequestBody CreateNoteRequest request) {
        NoteView created = noteService.createNote(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponseView.ok("Note created", created));
    }

    @GetMapping
    public ResponseEntity<ApiResponseView<List<NoteView>>> getNotes() {
        return ResponseEntity.ok(ApiResponseView.ok("Notes fetched", noteService.getAllNotes()));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponseView<NoteView>> getNoteById(@PathVariable Long id) {
        return noteService.getNoteById(id)
                .map(note -> ResponseEntity.ok(ApiResponseView.ok("Note fetched", note)))
                .orElseGet(() -> ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(ApiResponseView.error("Note not found: " + id)));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponseView<NoteView>> updateNote(
            @PathVariable Long id,
            @RequestBody CreateNoteRequest request
    ) {
        return noteService.updateNote(id, request)
                .map(updated -> ResponseEntity.ok(ApiResponseView.ok("Note updated", updated)))
                .orElseGet(() -> ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(ApiResponseView.error("Note not found: " + id)));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponseView<Void>> deleteNote(@PathVariable Long id) {
        if (!noteService.deleteNote(id)) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(ApiResponseView.error("Note not found: " + id));
        }
        return ResponseEntity.ok(ApiResponseView.ok("Note deleted", null));
    }
}
