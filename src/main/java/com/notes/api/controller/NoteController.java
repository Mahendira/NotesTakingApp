package com.notes.api.controller;

import com.notes.api.dto.*;
import com.notes.api.service.AiService;
import com.notes.api.service.NoteService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@Tag(name = "Notes & AI", description = "Personal note CRUD, search, pagination, sorting, and AI summarization")
@SecurityRequirement(name = "bearerAuth")
public class NoteController {

    private final NoteService noteService;
    private final AiService aiService;

    public NoteController(NoteService noteService, AiService aiService) {
        this.noteService = noteService;
        this.aiService = aiService;
    }

    @PostMapping("/notes")
    @Operation(summary = "Create a new note")
    public ResponseEntity<ApiResponse<NoteResponse>> createNote(
            Authentication authentication,
            @Valid @RequestBody NoteRequest request
    ) {
        NoteResponse created = noteService.createNote(authentication.getName(), request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Note created successfully", created));
    }

    @GetMapping("/notes")
    @Operation(summary = "List all notes belonging to the authenticated user")
    public ResponseEntity<ApiResponse<List<NoteResponse>>> getNotes(Authentication authentication) {
        List<NoteResponse> notes = noteService.getNotes(authentication.getName());
        return ResponseEntity.ok(ApiResponse.ok("Notes fetched", notes));
    }

    @GetMapping("/notes/{id}")
    @Operation(summary = "Get a single note by ID")
    public ResponseEntity<ApiResponse<NoteResponse>> getNoteById(
            Authentication authentication,
            @PathVariable Long id
    ) {
        NoteResponse note = noteService.getNoteById(authentication.getName(), id);
        return ResponseEntity.ok(ApiResponse.ok("Note fetched", note));
    }

    @PutMapping("/notes/{id}")
    @Operation(summary = "Update an existing note")
    public ResponseEntity<ApiResponse<NoteResponse>> updateNote(
            Authentication authentication,
            @PathVariable Long id,
            @Valid @RequestBody NoteRequest request
    ) {
        NoteResponse updated = noteService.updateNote(authentication.getName(), id, request);
        return ResponseEntity.ok(ApiResponse.ok("Note updated successfully", updated));
    }

    @DeleteMapping("/notes/{id}")
    @Operation(summary = "Delete a note by ID")
    public ResponseEntity<ApiResponse<Void>> deleteNote(
            Authentication authentication,
            @PathVariable Long id
    ) {
        noteService.deleteNote(authentication.getName(), id);
        return ResponseEntity.ok(ApiResponse.ok("Note deleted successfully", null));
    }

    @GetMapping("/notes/search")
    @Operation(summary = "Search user's notes containing text (case-insensitive)")
    public ResponseEntity<ApiResponse<List<NoteResponse>>> searchNotes(
            Authentication authentication,
            @RequestParam String text
    ) {
        List<NoteResponse> notes = noteService.searchNotes(authentication.getName(), text);
        return ResponseEntity.ok(ApiResponse.ok("Search completed", notes));
    }

    @GetMapping("/notes/exact")
    @Operation(summary = "Find user's notes matching exact text")
    public ResponseEntity<ApiResponse<List<NoteResponse>>> getNotesExact(
            Authentication authentication,
            @RequestParam String text
    ) {
        List<NoteResponse> notes = noteService.getNotesExact(authentication.getName(), text);
        return ResponseEntity.ok(ApiResponse.ok("Exact search completed", notes));
    }

    @GetMapping("/notes/page")
    @Operation(summary = "Get paginated notes for the authenticated user")
    public ResponseEntity<ApiResponse<List<NoteResponse>>> getNotesPage(
            Authentication authentication,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        List<NoteResponse> notes = noteService.getNotesPage(authentication.getName(), page, size);
        return ResponseEntity.ok(ApiResponse.ok("Notes page fetched", notes));
    }

    @GetMapping("/notes/sorted")
    @Operation(summary = "Get user's notes sorted alphabetically by text")
    public ResponseEntity<ApiResponse<List<NoteResponse>>> getNotesSorted(
            Authentication authentication,
            @RequestParam(defaultValue = "asc") String direction
    ) {
        List<NoteResponse> notes = noteService.getNotesSorted(authentication.getName(), direction);
        return ResponseEntity.ok(ApiResponse.ok("Sorted notes fetched", notes));
    }

    @PostMapping("/notes/{id}/summarize")
    @Operation(summary = "Summarize one of the user's saved notes by ID")
    public ResponseEntity<ApiResponse<AiResponse>> summarizeNote(
            Authentication authentication,
            @PathVariable Long id
    ) {
        NoteResponse note = noteService.getNoteById(authentication.getName(), id);
        AiResponse summary = aiService.summarize(note.text());
        return ResponseEntity.ok(ApiResponse.ok("Summary generated", summary));
    }

    @PostMapping("/ai/summarize")
    @Operation(summary = "Summarize arbitrary note text via Groq LLM (or local fallback)")
    public ResponseEntity<ApiResponse<AiResponse>> summarizeText(@Valid @RequestBody AiRequest request) {
        AiResponse summary = aiService.summarize(request.text());
        return ResponseEntity.ok(ApiResponse.ok("Summary generated", summary));
    }
}
