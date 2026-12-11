package com.notes.api.service;

import com.notes.api.dto.*;
import com.notes.api.exception.ConflictException;
import com.notes.api.exception.ResourceNotFoundException;
import com.notes.api.model.AuthProvider;
import com.notes.api.model.User;
import com.notes.api.repository.UserRepository;
import com.notes.api.security.JwtService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestClient;

import java.util.Map;
import java.util.Optional;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final RestClient restClient;
    private final String googleTokenInfoUrl;
    private final String googleClientId;

    public UserService(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            AuthenticationManager authenticationManager,
            JwtService jwtService,
            @Value("${app.oauth2.google.token-info-url:https://oauth2.googleapis.com/tokeninfo}") String googleTokenInfoUrl,
            @Value("${spring.security.oauth2.client.registration.google.client-id:}") String googleClientId
    ) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
        this.restClient = RestClient.create();
        this.googleTokenInfoUrl = googleTokenInfoUrl;
        this.googleClientId = googleClientId;
    }

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        String normalizedUsername = request.username().trim();
        String normalizedEmail = normalizeEmail(request.email());

        if (userRepository.existsByUsername(normalizedUsername)) {
            throw new ConflictException("Username is already taken: " + normalizedUsername);
        }
        if (normalizedEmail != null && userRepository.existsByEmail(normalizedEmail)) {
            throw new ConflictException("Email is already registered: " + normalizedEmail);
        }

        User user = new User(
                normalizedUsername,
                normalizedEmail,
                passwordEncoder.encode(request.password()),
                request.fullName() != null ? request.fullName().trim() : normalizedUsername,
                "ROLE_USER",
                AuthProvider.LOCAL,
                null
        );
        user = userRepository.save(user);
        return AuthResponse.of(jwtService.generateToken(user), user);
    }

    public AuthResponse login(LoginRequest request) {
        String identifier = request.username().trim();
        User user = userRepository.findByUsername(identifier)
                .or(() -> userRepository.findByEmail(identifier.toLowerCase()))
                .orElseThrow(() -> new BadCredentialsException("Invalid username or password"));

        if (!user.hasPassword()) {
            throw new BadCredentialsException(
                    "Password login is not configured for this Google account. Sign in with Google and call PUT /profile/credentials to set a username and password."
            );
        }

        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(user.getUsername(), request.password())
        );

        return AuthResponse.of(jwtService.generateToken(user), user);
    }

    @Transactional
    public User findOrCreateGoogleUser(String email, String fullName, String providerId) {
        String normalizedEmail = normalizeEmail(email);
        if (normalizedEmail == null) {
            throw new IllegalArgumentException("Google account email is required");
        }

        Optional<User> existing = Optional.empty();
        if (providerId != null && !providerId.isBlank()) {
            existing = userRepository.findByAuthProviderAndProviderId(AuthProvider.GOOGLE, providerId);
        }
        if (existing.isEmpty()) {
            existing = userRepository.findByEmail(normalizedEmail);
        }

        if (existing.isPresent()) {
            User user = existing.get();
            if (user.getProviderId() == null && providerId != null && !providerId.isBlank()) {
                user.setProviderId(providerId);
            }
            if ((user.getFullName() == null || user.getFullName().isBlank()) && fullName != null && !fullName.isBlank()) {
                user.setFullName(fullName.trim());
            }
            return userRepository.save(user);
        }

        String generatedUsername = generateUniqueUsername(normalizedEmail);
        User newUser = new User(
                generatedUsername,
                normalizedEmail,
                null,
                fullName != null && !fullName.isBlank() ? fullName.trim() : normalizedEmail,
                "ROLE_USER",
                AuthProvider.GOOGLE,
                providerId
        );
        return userRepository.save(newUser);
    }

    @Transactional
    public AuthResponse authenticateWithGoogleIdToken(String idToken) {
        @SuppressWarnings("unchecked")
        Map<String, Object> tokenInfo = restClient.get()
                .uri(googleTokenInfoUrl + "?id_token={idToken}", idToken)
                .retrieve()
                .body(Map.class);

        if (tokenInfo == null || tokenInfo.get("email") == null) {
            throw new BadCredentialsException("Invalid Google ID token");
        }

        Object emailVerified = tokenInfo.get("email_verified");
        if (emailVerified != null && !"true".equalsIgnoreCase(emailVerified.toString())) {
            throw new BadCredentialsException("Google email address is not verified");
        }

        if (googleClientId != null && !googleClientId.isBlank() && !googleClientId.startsWith("demo-")) {
            Object aud = tokenInfo.get("aud");
            if (aud == null || !googleClientId.equals(aud.toString())) {
                throw new BadCredentialsException("Google ID token audience does not match this application");
            }
        }

        String email = tokenInfo.get("email").toString();
        String name = tokenInfo.get("name") != null ? tokenInfo.get("name").toString() : email;
        String sub = tokenInfo.get("sub") != null ? tokenInfo.get("sub").toString() : null;

        User user = findOrCreateGoogleUser(email, name, sub);
        return AuthResponse.of(jwtService.generateToken(user), user);
    }

    @Transactional
    public AuthResponse setCredentials(String currentUsername, SetCredentialsRequest request) {
        User user = getByUsername(currentUsername);

        if (user.hasPassword()) {
            if (request.currentPassword() == null || !passwordEncoder.matches(request.currentPassword(), user.getPassword())) {
                throw new BadCredentialsException("Current password is required and must match your existing password");
            }
        }

        if (request.username() != null && !request.username().isBlank()) {
            String desiredUsername = request.username().trim();
            if (!desiredUsername.equals(user.getUsername())) {
                if (userRepository.existsByUsername(desiredUsername)) {
                    throw new ConflictException("Username is already taken: " + desiredUsername);
                }
                user.setUsername(desiredUsername);
            }
        }

        user.setPassword(passwordEncoder.encode(request.password()));
        user = userRepository.save(user);

        return AuthResponse.of(jwtService.generateToken(user), user);
    }

    public User getByUsername(String username) {
        return userRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + username));
    }

    private String generateUniqueUsername(String email) {
        if (!userRepository.existsByUsername(email)) {
            return email;
        }
        String base = email.contains("@") ? email.substring(0, email.indexOf('@')) : email;
        int suffix = 1;
        while (userRepository.existsByUsername(base + suffix)) {
            suffix++;
        }
        return base + suffix;
    }

    private String normalizeEmail(String email) {
        if (email == null || email.isBlank()) {
            return null;
        }
        return email.trim().toLowerCase();
    }
}
