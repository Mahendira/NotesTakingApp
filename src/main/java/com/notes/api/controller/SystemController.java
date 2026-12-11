package com.notes.api.controller;

import com.notes.api.dto.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@Tag(name = "System", description = "Public status, health check, and admin endpoints")
public class SystemController {

    @GetMapping("/")
    @Operation(summary = "API welcome and quick links")
    public ResponseEntity<ApiResponse<Map<String, Object>>> home() {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("service", "notes-api-oauth");
        body.put("status", "UP");
        body.put("swaggerUi", "/swagger-ui.html");
        body.put("openApiDocs", "/v3/api-docs");
        body.put("googleOAuth2Login", "/oauth2/authorization/google");
        body.put("register", "POST /auth/register");
        body.put("login", "POST /auth/login");
        return ResponseEntity.ok(ApiResponse.ok("Notes API is running", body));
    }

    @GetMapping("/health")
    @Operation(summary = "Health check endpoint for DigitalOcean App Platform")
    public ResponseEntity<Map<String, Object>> health() {
        return ResponseEntity.ok(Map.of(
                "status", "UP",
                "timestamp", Instant.now().toString()
        ));
    }

    @GetMapping("/admin")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(summary = "Admin-only endpoint requiring ROLE_ADMIN")
    public ResponseEntity<ApiResponse<String>> admin() {
        return ResponseEntity.ok(ApiResponse.ok("Admin access granted", "Welcome Admin!"));
    }
}
