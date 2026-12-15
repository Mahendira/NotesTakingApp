package com.notes.api.view;

import com.notes.api.model.User;

import java.time.Instant;

public record UserView(
        Long id,
        String username,
        String email,
        String fullName,
        String role,
        String authProvider,
        Instant createdAt
) {
    public static UserView from(User user) {
        return new UserView(
                user.getId(),
                user.getUsername(),
                user.getEmail(),
                user.getFullName(),
                user.getRole(),
                user.getAuthProvider().name(),
                user.getCreatedAt()
        );
    }
}
