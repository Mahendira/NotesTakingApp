package com.notes.api.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.notes.api.model.User;
import com.notes.api.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class AuthAndJwtTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private JwtService jwtService;

    @Test
    void registerLoginProfileHashingAndTokenValidation() throws Exception {
        // 1. Successful registration
        MvcResult regResult = mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "username": "auth_user",
                                  "email": "auth_user@example.com",
                                  "password": "SecretPassword123!"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.token").isNotEmpty())
                .andExpect(jsonPath("$.data.username").value("auth_user"))
                .andReturn();

        // 2. Password is hashed with BCrypt in database
        User saved = userRepository.findByUsername("auth_user").orElseThrow();
        assertThat(saved.getPassword()).isNotEqualTo("SecretPassword123!");
        assertThat(saved.getPassword()).startsWith("$2");

        // 3. Duplicate username returns 409 Conflict
        mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "username": "auth_user",
                                  "password": "AnotherPassword123!"
                                }
                                """))
                .andExpect(status().isConflict());

        // 4. Invalid password returns 401 Unauthorized
        mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "username": "auth_user",
                                  "password": "WrongPassword!"
                                }
                                """))
                .andExpect(status().isUnauthorized());

        // 5. Valid login returns JWT and accesses /profile
        MvcResult loginResult = mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "username": "auth_user",
                                  "password": "SecretPassword123!"
                                }
                                """))
                .andExpect(status().isOk())
                .andReturn();

        String token = objectMapper.readTree(loginResult.getResponse().getContentAsString())
                .path("data").path("token").asText();
        assertThat(jwtService.isValid(token)).isTrue();
        assertThat(objectMapper.readTree(regResult.getResponse().getContentAsString())
                .path("data").path("token").asText()).isNotBlank();

        mockMvc.perform(get("/profile").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.username").value("auth_user"));

        // 6. Missing, invalid, and expired tokens return 401
        mockMvc.perform(get("/profile"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/profile").header("Authorization", "Bearer invalid.jwt.token"))
                .andExpect(status().isUnauthorized());

        String expiredToken = jwtService.generateToken(saved, -1000L);
        assertThat(jwtService.isValid(expiredToken)).isFalse();
        mockMvc.perform(get("/profile").header("Authorization", "Bearer " + expiredToken))
                .andExpect(status().isUnauthorized());
    }
}
