package com.notes.api.controller;

import com.notes.api.dto.ApiResponse;
import com.notes.api.dto.AuthResponse;
import com.notes.api.dto.ProfileResponse;
import com.notes.api.dto.SetCredentialsRequest;
import com.notes.api.model.User;
import com.notes.api.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/profile")
@Tag(name = "Profile", description = "Authenticated user profile and custom username/password management")
@SecurityRequirement(name = "bearerAuth")
public class ProfileController {

    private final UserService userService;

    public ProfileController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping
    @Operation(summary = "Get the currently authenticated user's profile")
    public ResponseEntity<ApiResponse<ProfileResponse>> getProfile(Authentication authentication) {
        User user = userService.getByUsername(authentication.getName());
        return ResponseEntity.ok(ApiResponse.ok("Profile fetched", ProfileResponse.from(user)));
    }

    @PutMapping("/credentials")
    @Operation(
            summary = "Set or update custom username and password",
            description = "Google OAuth users can set their own username and password without a currentPassword so they can also log in via POST /auth/login. Users with an existing password must provide currentPassword."
    )
    public ResponseEntity<ApiResponse<AuthResponse>> setCredentials(
            Authentication authentication,
            @Valid @RequestBody SetCredentialsRequest request
    ) {
        AuthResponse updated = userService.setCredentials(authentication.getName(), request);
        return ResponseEntity.ok(ApiResponse.ok("Credentials updated successfully", updated));
    }
}
