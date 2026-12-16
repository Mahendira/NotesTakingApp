package com.notes.api.dto;

import com.notes.api.model.User;

public record ProfileResponse(Long id, String username, String email, String role) {
    public static ProfileResponse from(User user) {
        return new ProfileResponse(user.getId(), user.getUsername(), user.getEmail(), user.getRole());
    }
}
