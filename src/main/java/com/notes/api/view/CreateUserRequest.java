package com.notes.api.view;

public record CreateUserRequest(
        String username,
        String email,
        String fullName,
        String authProvider
) {
}
