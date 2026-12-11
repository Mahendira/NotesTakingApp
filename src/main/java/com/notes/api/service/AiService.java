package com.notes.api.service;

import com.notes.api.dto.AiResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Map;

@Service
public class AiService {

    private final String apiKey;
    private final String model;
    private final RestClient restClient;

    public AiService(
            @Value("${app.ai.groq.api-key:}") String apiKey,
            @Value("${app.ai.groq.base-url:https://api.groq.com/openai/v1}") String baseUrl,
            @Value("${app.ai.groq.model:llama-3.1-8b-instant}") String model
    ) {
        this.apiKey = apiKey != null ? apiKey.trim() : "";
        this.model = model;
        this.restClient = RestClient.builder()
                .baseUrl(baseUrl)
                .build();
    }

    public AiResponse summarize(String text) {
        if (!apiKey.isBlank()) {
            try {
                String groqSummary = callGroq(text);
                if (groqSummary != null && !groqSummary.isBlank()) {
                    return new AiResponse(groqSummary.trim(), "groq:" + model);
                }
            } catch (Exception ignored) {
                // Fall back cleanly to local extractive summarization if external LLM call fails
            }
        }
        return new AiResponse(extractiveSummary(text), "local-extractive");
    }

    @SuppressWarnings("unchecked")
    private String callGroq(String text) {
        String systemPrompt = "You are a concise note-taking assistant. Summarize the user's note clearly in 1-3 sentences.";
        Map<String, Object> payload = Map.of(
                "model", model,
                "messages", List.of(
                        Map.of("role", "system", "content", systemPrompt),
                        Map.of("role", "user", "content", text)
                )
        );

        Map<String, Object> response = restClient.post()
                .uri("/chat/completions")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + apiKey)
                .contentType(MediaType.APPLICATION_JSON)
                .body(payload)
                .retrieve()
                .body(Map.class);

        if (response == null || !(response.get("choices") instanceof List<?> choices) || choices.isEmpty()) {
            return null;
        }
        Object first = choices.get(0);
        if (first instanceof Map<?, ?> choice && choice.get("message") instanceof Map<?, ?> message) {
            Object content = message.get("content");
            return content != null ? content.toString() : null;
        }
        return null;
    }

    private String extractiveSummary(String text) {
        String cleaned = text.replaceAll("\\s+", " ").trim();
        String[] sentences = cleaned.split("(?<=[.!?])\\s+");
        if (sentences.length <= 2) {
            return cleaned.length() > 240 ? cleaned.substring(0, 237) + "..." : cleaned;
        }
        String summary = sentences[0] + " " + sentences[1];
        return summary.length() > 280 ? summary.substring(0, 277) + "..." : summary;
    }
}
