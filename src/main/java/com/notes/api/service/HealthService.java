package com.notes.api.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

@Service
public class HealthService {

    private final String applicationName;
    private final Instant startedAt;

    public HealthService(@Value("${spring.application.name:notes-taking-app}") String applicationName) {
        this.applicationName = applicationName;
        this.startedAt = Instant.now();
    }

    public Map<String, Object> checkHealth() {
        Instant now = Instant.now();
        Map<String, Object> health = new LinkedHashMap<>();
        health.put("status", "UP");
        health.put("service", applicationName);
        health.put("uptimeSeconds", Duration.between(startedAt, now).getSeconds());
        health.put("timestamp", now.toString());
        return health;
    }
}
