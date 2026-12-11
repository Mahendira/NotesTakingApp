package com.notes.api.repository;

import com.notes.api.model.Note;
import com.notes.api.model.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface NoteRepository extends JpaRepository<Note, Long> {
    List<Note> findByUserOrderByUpdatedAtDesc(User user);
    Page<Note> findByUser(User user, Pageable pageable);
    List<Note> findByUserOrderByTextAsc(User user);
    List<Note> findByUserOrderByTextDesc(User user);
    List<Note> findByUserAndTextContainingIgnoreCase(User user, String text);
    List<Note> findByUserAndText(User user, String text);
}
