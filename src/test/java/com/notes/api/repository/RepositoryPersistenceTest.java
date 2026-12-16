package com.notes.api.repository;

import com.notes.api.model.Note;
import com.notes.api.model.User;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
class RepositoryPersistenceTest {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private NoteRepository noteRepository;

    @Test
    void persistsUserAndOwnedNotes() {
        User alice = userRepository.save(new User("alice", "alice@example.com", "hashed-pw", "ROLE_USER"));
        noteRepository.save(new Note("First Note", "Relational ownership works", alice));

        List<Note> notes = noteRepository.findByUserOrderByUpdatedAtDesc(alice);
        assertThat(notes).hasSize(1);
        assertThat(notes.get(0).getTitle()).isEqualTo("First Note");
        assertThat(notes.get(0).getUser().getUsername()).isEqualTo("alice");
        assertThat(notes.get(0).getCreatedAt()).isNotNull();
    }
}
