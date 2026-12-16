package com.notes.api.service;

import com.notes.api.dto.AuthResponse;
import com.notes.api.dto.LoginRequest;
import com.notes.api.dto.RegisterRequest;
import com.notes.api.exception.ConflictException;
import com.notes.api.exception.ResourceNotFoundException;
import com.notes.api.model.User;
import com.notes.api.repository.UserRepository;
import com.notes.api.security.JwtService;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;

    public UserService(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            AuthenticationManager authenticationManager,
            JwtService jwtService
    ) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
    }

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        String username = request.username().trim();
        String email = (request.email() != null && !request.email().isBlank())
                ? request.email().trim().toLowerCase()
                : null;

        if (userRepository.existsByUsername(username)) {
            throw new ConflictException("Username already exists: " + username);
        }
        if (email != null && userRepository.existsByEmail(email)) {
            throw new ConflictException("Email already registered: " + email);
        }

        User user = userRepository.save(new User(
                username,
                email,
                passwordEncoder.encode(request.password()),
                "ROLE_USER"
        ));
        return AuthResponse.of(jwtService.generateToken(user), user);
    }

    public AuthResponse login(LoginRequest request) {
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.username().trim(), request.password())
        );
        User user = getByUsername(request.username().trim());
        return AuthResponse.of(jwtService.generateToken(user), user);
    }

    public User getByUsername(String username) {
        return userRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + username));
    }
}
