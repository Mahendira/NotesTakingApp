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
class NoteCrudTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void crudOperationsAndOwnershipIsolation() throws Exception {
        String aliceToken = registerAndGetToken("crud_alice", "AlicePass123!");
        String bobToken = registerAndGetToken("crud_bob", "BobPass123!");

        // POST /notes -> 201 Created
        MvcResult created = mockMvc.perform(post("/notes")
                        .header("Authorization", "Bearer " + aliceToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Design Notes",
                                  "text": "DTOs decouple external API contract from JPA entities."
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.title").value("Design Notes"))
                .andReturn();

        long noteId = objectMapper.readTree(created.getResponse().getContentAsString())
                .path("data").path("id").asLong();

        // GET /notes -> 200 OK
        mockMvc.perform(get("/notes").header("Authorization", "Bearer " + aliceToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1));

        // GET /notes/{id} -> 200 OK
        mockMvc.perform(get("/notes/" + noteId).header("Authorization", "Bearer " + aliceToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value(noteId));

        // PUT /notes/{id} -> 200 OK
        mockMvc.perform(put("/notes/" + noteId)
                        .header("Authorization", "Bearer " + aliceToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Updated Design Notes",
                                  "text": "Updated content"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.title").value("Updated Design Notes"));

        // Ownership isolation: Bob gets 403 Forbidden
        mockMvc.perform(get("/notes/" + noteId).header("Authorization", "Bearer " + bobToken))
                .andExpect(status().isForbidden());
        mockMvc.perform(delete("/notes/" + noteId).header("Authorization", "Bearer " + bobToken))
                .andExpect(status().isForbidden());

        // DELETE /notes/{id} -> 200 OK, then 404 Not Found
        mockMvc.perform(delete("/notes/" + noteId).header("Authorization", "Bearer " + aliceToken))
                .andExpect(status().isOk());
        mockMvc.perform(get("/notes/" + noteId).header("Authorization", "Bearer " + aliceToken))
                .andExpect(status().isNotFound());
    }

    private String registerAndGetToken(String username, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "username": "%s",
                                  "password": "%s"
                                }
                                """.formatted(username, password)))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString())
                .path("data").path("token").asText();
    }
}
