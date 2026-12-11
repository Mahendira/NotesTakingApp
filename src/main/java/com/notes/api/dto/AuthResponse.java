package com.notes.api.dto;

import com.notes.api.model.User;

public record AuthResponse(
        String token,
        String tokenType,
        String username,
        String email,
        String fullName,
        String role,
        String authProvider,
        boolean passwordSet
) {
    public static AuthResponse of(String token, User user) {
        return new AuthResponse(
                token,
                "Bearer",
                user.getUsername(),
                user.getEmail(),
                user.getFullName(),
                user.getRole(),
                user.getAuthProvider().name(),
                user.hasPassword()
        );
    }
}
