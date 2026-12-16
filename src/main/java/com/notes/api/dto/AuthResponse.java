package com.notes.api.dto;

import com.notes.api.model.User;

public record AuthResponse(String token, String tokenType, String username, String email, String role) {
    public static AuthResponse of(String token, User user) {
        return new AuthResponse(token, "Bearer", user.getUsername(), user.getEmail(), user.getRole());
    }
}
