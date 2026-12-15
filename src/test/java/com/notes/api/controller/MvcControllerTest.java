package com.notes.api.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class MvcControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void userAndNoteMvcEndpointsWorkEndToEnd() throws Exception {
        MvcResult userResult = mockMvc.perform(post("/api/v1/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "username": "jane_doe",
                                  "email": "jane@gmail.com",
                                  "fullName": "Jane Doe",
                                  "authProvider": "GOOGLE"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.username").value("jane_doe"))
                .andExpect(jsonPath("$.data.authProvider").value("GOOGLE"))
                .andReturn();

        long userId = objectMapper.readTree(userResult.getResponse().getContentAsString())
                .path("data").path("id").asLong();

        mockMvc.perform(get("/api/v1/users/" + userId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.email").value("jane@gmail.com"));

        MvcResult noteResult = mockMvc.perform(post("/api/v1/notes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "userId": %d,
                                  "title": "MVC Step 3",
                                  "text": "Model, View, and Controller classes created."
                                }
                                """.formatted(userId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.title").value("MVC Step 3"))
                .andReturn();

        long noteId = objectMapper.readTree(noteResult.getResponse().getContentAsString())
                .path("data").path("id").asLong();

        mockMvc.perform(put("/api/v1/notes/" + noteId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "MVC Step 3 Updated",
                                  "text": "Updated note content."
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.title").value("MVC Step 3 Updated"));

        mockMvc.perform(delete("/api/v1/notes/" + noteId))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/notes/" + noteId))
                .andExpect(status().isNotFound());
    }
}
