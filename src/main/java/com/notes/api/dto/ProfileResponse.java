package com.notes.api.dto;

import com.notes.api.model.User;

public record ProfileResponse(
        Long id,
        String username,
        String email,
        String fullName,
        String role,
        String authProvider,
        boolean passwordSet
) {
    public static ProfileResponse from(User user) {
        return new ProfileResponse(
                user.getId(),
                user.getUsername(),
                user.getEmail(),
                user.getFullName(),
                user.getRole(),
                user.getAuthProvider().name(),
                user.hasPassword()
        );
    }
}
