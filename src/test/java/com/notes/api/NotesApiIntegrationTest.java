package com.notes.api;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.notes.api.security.OAuth2AuthenticationSuccessHandler;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.oauth2.core.user.DefaultOAuth2User;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class NotesApiIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private OAuth2AuthenticationSuccessHandler oAuth2SuccessHandler;

    @Test
    void publicEndpointsAndOpenApiDocsAreAccessible() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.googleOAuth2Login").value("/oauth2/authorization/google"));

        mockMvc.perform(get("/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));

        mockMvc.perform(get("/auth/oauth2/info"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.googleAuthorizationUrl").value("/oauth2/authorization/google"));

        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.openapi").exists());
    }

    @Test
    void localRegisterLoginNoteCrudSearchPaginationAndAiSummarize() throws Exception {
        // 1. Register local user
        MvcResult regResult = mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "username": "alice_local",
                                  "email": "alice.local@example.com",
                                  "password": "Password123!",
                                  "fullName": "Alice Local"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.token").isNotEmpty())
                .andExpect(jsonPath("$.data.authProvider").value("LOCAL"))
                .andExpect(jsonPath("$.data.passwordSet").value(true))
                .andReturn();

        // Duplicate username returns 409 Conflict
        mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "username": "alice_local",
                                  "password": "Password123!"
                                }
                                """))
                .andExpect(status().isConflict());

        // 2. Login with username and password
        MvcResult loginResult = mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "username": "alice_local",
                                  "password": "Password123!"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.token").isNotEmpty())
                .andReturn();

        String aliceToken = extractToken(loginResult);
        assertThat(extractToken(regResult)).isNotBlank();

        // Unauthenticated request to /notes returns 401
        mockMvc.perform(get("/notes"))
                .andExpect(status().isUnauthorized());

        // ROLE_USER accessing /admin returns 403
        mockMvc.perform(get("/admin").header("Authorization", "Bearer " + aliceToken))
                .andExpect(status().isForbidden());

        // 3. Create notes
        MvcResult note1Result = mockMvc.perform(post("/notes")
                        .header("Authorization", "Bearer " + aliceToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Architecture",
                                  "text": "Spring Boot makes Java backend APIs fast to build. OAuth2 lets Gmail users sign in safely. JWT keeps API calls stateless."
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.id").isNumber())
                .andExpect(jsonPath("$.data.title").value("Architecture"))
                .andReturn();

        long note1Id = objectMapper.readTree(note1Result.getResponse().getContentAsString())
                .path("data").path("id").asLong();

        mockMvc.perform(post("/notes")
                        .header("Authorization", "Bearer " + aliceToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Groceries",
                                  "text": "Buy coffee beans and oats"
                                }
                                """))
                .andExpect(status().isCreated());

        // 4. List, search, exact, page, sort
        mockMvc.perform(get("/notes").header("Authorization", "Bearer " + aliceToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(2));

        mockMvc.perform(get("/notes/search").param("text", "coffee")
                        .header("Authorization", "Bearer " + aliceToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1));

        mockMvc.perform(get("/notes/exact").param("text", "Buy coffee beans and oats")
                        .header("Authorization", "Bearer " + aliceToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1));

        mockMvc.perform(get("/notes/page").param("page", "0").param("size", "1")
                        .header("Authorization", "Bearer " + aliceToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1));

        mockMvc.perform(get("/notes/sorted").param("direction", "asc")
                        .header("Authorization", "Bearer " + aliceToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].text").value("Buy coffee beans and oats"));

        // 5. Update note
        mockMvc.perform(put("/notes/" + note1Id)
                        .header("Authorization", "Bearer " + aliceToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Updated Architecture",
                                  "text": "Spring Boot 3 with Java 21 powers this API. It supports Google OAuth2 and JWT. It deploys cleanly to DigitalOcean."
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.title").value("Updated Architecture"));

        // 6. AI Summarize (both saved note and arbitrary text)
        mockMvc.perform(post("/notes/" + note1Id + "/summarize")
                        .header("Authorization", "Bearer " + aliceToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.summary").isNotEmpty())
                .andExpect(jsonPath("$.data.provider").value("local-extractive"));

        mockMvc.perform(post("/ai/summarize")
                        .header("Authorization", "Bearer " + aliceToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "text": "First sentence about notes. Second sentence about security. Third sentence about deployment."
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.summary").isNotEmpty());

        // 7. Ownership isolation: second user cannot access or delete Alice's note
        MvcResult bobReg = mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "username": "bob_local",
                                  "password": "BobPassword123!"
                                }
                                """))
                .andExpect(status().isCreated())
                .andReturn();
        String bobToken = extractToken(bobReg);

        mockMvc.perform(get("/notes/" + note1Id).header("Authorization", "Bearer " + bobToken))
                .andExpect(status().isForbidden());
        mockMvc.perform(delete("/notes/" + note1Id).header("Authorization", "Bearer " + bobToken))
                .andExpect(status().isForbidden());

        // 8. Alice deletes her own note
        mockMvc.perform(delete("/notes/" + note1Id).header("Authorization", "Bearer " + aliceToken))
                .andExpect(status().isOk());
        mockMvc.perform(get("/notes/" + note1Id).header("Authorization", "Bearer " + aliceToken))
                .andExpect(status().isNotFound());
    }

    @Test
    void googleOAuth2UserCanLoginAccessNotesAndSetCustomUsernameAndPassword() throws Exception {
        // 1. Simulate real Spring Security OAuth2 callback from Google for a Gmail user
        DefaultOAuth2User googlePrincipal = new DefaultOAuth2User(
                List.of(new SimpleGrantedAuthority("ROLE_USER")),
                Map.of(
                        "sub", "google-oauth-sub-999",
                        "email", "gmail.user@gmail.com",
                        "name", "Gmail User"
                ),
                "sub"
        );
        OAuth2AuthenticationToken oauthToken = new OAuth2AuthenticationToken(
                googlePrincipal,
                googlePrincipal.getAuthorities(),
                "google"
        );

        MockHttpServletRequest req = new MockHttpServletRequest();
        MockHttpServletResponse res = new MockHttpServletResponse();
        oAuth2SuccessHandler.onAuthenticationSuccess(req, res, oauthToken);

        assertThat(res.getStatus()).isEqualTo(200);
        JsonNode oauthBody = objectMapper.readTree(res.getContentAsString());
        assertThat(oauthBody.path("success").asBoolean()).isTrue();
        assertThat(oauthBody.path("data").path("authProvider").asText()).isEqualTo("GOOGLE");
        assertThat(oauthBody.path("data").path("email").asText()).isEqualTo("gmail.user@gmail.com");
        assertThat(oauthBody.path("data").path("passwordSet").asBoolean()).isFalse();

        String googleJwt = oauthBody.path("data").path("token").asText();
        assertThat(googleJwt).isNotBlank();

        // 2. Gmail user can immediately view profile and create notes using the issued JWT
        mockMvc.perform(get("/profile").header("Authorization", "Bearer " + googleJwt))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.email").value("gmail.user@gmail.com"))
                .andExpect(jsonPath("$.data.authProvider").value("GOOGLE"))
                .andExpect(jsonPath("$.data.passwordSet").value(false));

        mockMvc.perform(post("/notes")
                        .header("Authorization", "Bearer " + googleJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Gmail Note",
                                  "text": "Created right after Google OAuth2 login"
                                }
                                """))
                .andExpect(status().isCreated());

        // 3. Before setting password, /auth/login fails cleanly with 401
        mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "username": "gmail.user@gmail.com",
                                  "password": "AnyPassword123!"
                                }
                                """))
                .andExpect(status().isUnauthorized());

        // 4. Gmail user sets their own custom username and password (no currentPassword needed first time)
        MvcResult setCredsResult = mockMvc.perform(put("/profile/credentials")
                        .header("Authorization", "Bearer " + googleJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "username": "gmail_custom_user",
                                  "password": "MyCustomPassword123!"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.username").value("gmail_custom_user"))
                .andExpect(jsonPath("$.data.passwordSet").value(true))
                .andExpect(jsonPath("$.data.token").isNotEmpty())
                .andReturn();

        String updatedJwt = extractToken(setCredsResult);

        // 5. User can now log in via POST /auth/login using their custom username OR Gmail address
        mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "username": "gmail_custom_user",
                                  "password": "MyCustomPassword123!"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.token").isNotEmpty());

        mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "username": "gmail.user@gmail.com",
                                  "password": "MyCustomPassword123!"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.username").value("gmail_custom_user"));

        // 6. Existing notes created under Google login are still accessible with the new username/password JWT
        mockMvc.perform(get("/notes").header("Authorization", "Bearer " + updatedJwt))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1))
                .andExpect(jsonPath("$.data[0].title").value("Gmail Note"));

        // 7. Changing password again now requires currentPassword
        mockMvc.perform(put("/profile/credentials")
                        .header("Authorization", "Bearer " + updatedJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "password": "NewPassword456!"
                                }
                                """))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(put("/profile/credentials")
                        .header("Authorization", "Bearer " + updatedJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "currentPassword": "MyCustomPassword123!",
                                  "password": "NewPassword456!"
                                }
                                """))
                .andExpect(status().isOk());
    }

    @Test
    void demoGoogleOAuthEndpointWorksForLocalDemo() throws Exception {
        MvcResult result = mockMvc.perform(post("/auth/oauth2/demo/google")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "demo.gmail@gmail.com",
                                  "fullName": "Demo Gmail"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.authProvider").value("GOOGLE"))
                .andExpect(jsonPath("$.data.token").isNotEmpty())
                .andReturn();

        String token = extractToken(result);
        mockMvc.perform(get("/profile").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.email").value("demo.gmail@gmail.com"));
    }

    private String extractToken(MvcResult result) throws Exception {
        return objectMapper.readTree(result.getResponse().getContentAsString())
                .path("data")
                .path("token")
                .asText();
    }
}
