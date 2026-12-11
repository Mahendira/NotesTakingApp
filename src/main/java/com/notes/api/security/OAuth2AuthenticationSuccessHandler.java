package com.notes.api.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.notes.api.dto.ApiResponse;
import com.notes.api.dto.AuthResponse;
import com.notes.api.model.User;
import com.notes.api.service.UserService;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.stereotype.Component;
import org.springframework.web.util.UriComponentsBuilder;

import java.io.IOException;

@Component
public class OAuth2AuthenticationSuccessHandler implements AuthenticationSuccessHandler {

    private final UserService userService;
    private final JwtService jwtService;
    private final ObjectMapper objectMapper;
    private final String redirectUri;

    public OAuth2AuthenticationSuccessHandler(
            UserService userService,
            JwtService jwtService,
            ObjectMapper objectMapper,
            @Value("${app.oauth2.redirect-uri:}") String redirectUri
    ) {
        this.userService = userService;
        this.jwtService = jwtService;
        this.objectMapper = objectMapper;
        this.redirectUri = redirectUri;
    }

    @Override
    public void onAuthenticationSuccess(
            HttpServletRequest request,
            HttpServletResponse response,
            Authentication authentication
    ) throws IOException, ServletException {
        OAuth2User oAuth2User = (OAuth2User) authentication.getPrincipal();
        String email = oAuth2User.getAttribute("email");
        String name = oAuth2User.getAttribute("name");
        String sub = oAuth2User.getAttribute("sub");

        User user = userService.findOrCreateGoogleUser(email, name, sub);
        String token = jwtService.generateToken(user);

        if (redirectUri != null && !redirectUri.isBlank()) {
            String target = UriComponentsBuilder.fromUriString(redirectUri)
                    .queryParam("token", token)
                    .build()
                    .toUriString();
            response.sendRedirect(target);
            return;
        }

        AuthResponse authResponse = AuthResponse.of(token, user);
        response.setStatus(HttpServletResponse.SC_OK);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        objectMapper.writeValue(
                response.getOutputStream(),
                ApiResponse.ok("Google OAuth2 login successful", authResponse)
        );
    }
}
