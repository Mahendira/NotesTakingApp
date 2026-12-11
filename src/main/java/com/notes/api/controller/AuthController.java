package com.notes.api.controller;

import com.notes.api.dto.*;
import com.notes.api.exception.ForbiddenException;
import com.notes.api.model.User;
import com.notes.api.security.JwtService;
import com.notes.api.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/auth")
@Tag(name = "Authentication", description = "Username/password and Google (Gmail) OAuth2 authentication endpoints")
public class AuthController {

    private final UserService userService;
    private final JwtService jwtService;
    private final String googleClientId;
    private final boolean demoOAuthEnabled;

    public AuthController(
            UserService userService,
            JwtService jwtService,
            @Value("${spring.security.oauth2.client.registration.google.client-id:}") String googleClientId,
            @Value("${app.oauth2.demo-enabled:false}") boolean demoOAuthEnabled
    ) {
        this.userService = userService;
        this.jwtService = jwtService;
        this.googleClientId = googleClientId;
        this.demoOAuthEnabled = demoOAuthEnabled;
    }

    @PostMapping("/register")
    @Operation(summary = "Register a new user with custom username and password")
    public ResponseEntity<ApiResponse<AuthResponse>> register(@Valid @RequestBody RegisterRequest request) {
        AuthResponse response = userService.register(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("User registered successfully", response));
    }

    @PostMapping("/login")
    @Operation(summary = "Login with username (or email) and password to receive a JWT")
    public ResponseEntity<ApiResponse<AuthResponse>> login(@Valid @RequestBody LoginRequest request) {
        AuthResponse response = userService.login(request);
        return ResponseEntity.ok(ApiResponse.ok("Login successful", response));
    }

    @PostMapping("/oauth2/google/token")
    @Operation(summary = "Exchange a Google OAuth2 ID token for a backend JWT")
    public ResponseEntity<ApiResponse<AuthResponse>> loginWithGoogleToken(@Valid @RequestBody GoogleTokenRequest request) {
        AuthResponse response = userService.authenticateWithGoogleIdToken(request.idToken());
        return ResponseEntity.ok(ApiResponse.ok("Google token authentication successful", response));
    }

    @PostMapping("/oauth2/demo/google")
    @Operation(summary = "Local demo endpoint to simulate a Google/Gmail OAuth2 login without Google Cloud credentials")
    public ResponseEntity<ApiResponse<AuthResponse>> demoGoogleLogin(@Valid @RequestBody DemoGoogleLoginRequest request) {
        if (!demoOAuthEnabled) {
            throw new ForbiddenException("Demo Google OAuth endpoint is disabled. Use /oauth2/authorization/google.");
        }
        String sub = (request.googleSub() != null && !request.googleSub().isBlank())
                ? request.googleSub().trim()
                : "demo-google-" + request.email().trim().toLowerCase();
        User user = userService.findOrCreateGoogleUser(request.email(), request.fullName(), sub);
        AuthResponse response = AuthResponse.of(jwtService.generateToken(user), user);
        return ResponseEntity.ok(ApiResponse.ok("Demo Google OAuth2 login successful", response));
    }

    @GetMapping("/oauth2/info")
    @Operation(summary = "Inspect Google OAuth2 login endpoints and configuration status")
    public ResponseEntity<ApiResponse<Map<String, Object>>> oauthInfo() {
        boolean realGoogleConfigured = googleClientId != null
                && !googleClientId.isBlank()
                && !googleClientId.startsWith("demo-");

        Map<String, Object> info = new LinkedHashMap<>();
        info.put("googleAuthorizationUrl", "/oauth2/authorization/google");
        info.put("googleCallbackPath", "/login/oauth2/code/google");
        info.put("googleIdTokenExchangeEndpoint", "POST /auth/oauth2/google/token");
        info.put("googleClientConfigured", realGoogleConfigured);
        info.put("demoGoogleLoginEnabled", demoOAuthEnabled);
        if (demoOAuthEnabled) {
            info.put("demoGoogleLoginEndpoint", "POST /auth/oauth2/demo/google");
        }
        info.put("setCustomCredentialsEndpoint", "PUT /profile/credentials");
        return ResponseEntity.ok(ApiResponse.ok("OAuth2 configuration info", info));
    }
}
