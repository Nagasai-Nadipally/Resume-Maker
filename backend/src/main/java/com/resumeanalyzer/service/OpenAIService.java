package com.resumeanalyzer.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Map;

/**
 * Thin wrapper around the OpenAI Chat Completions API.
 * Swap this out for a local LLM (Ollama, LM Studio, etc.) by changing the
 * base URL and request/response shape if you don't want to use OpenAI directly.
 */
@Service
public class OpenAIService {

    private final RestClient restClient;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Value("${openai.api.key}")
    private String apiKey;

    @Value("${openai.api.url}")
    private String apiUrl;

    @Value("${openai.api.model}")
    private String model;

    @Value("${openai.api.json-mode:true}")
    private boolean jsonMode;

    @Value("${openai.api.temperature:0}")
    private double temperature;

    public OpenAIService() {
        this.restClient = RestClient.create();
    }

    /**
     * Sends a system + user prompt to the model and returns the raw text response.
     * The caller is responsible for asking the model to return JSON and for parsing it.
     */
    public String complete(String systemPrompt, String userPrompt) {
        if (apiKey == null || apiKey.isBlank()) {
            throw new IllegalStateException(
                    "OPENAI_API_KEY is not set. Export it (any non-empty value works for local providers like Ollama) before starting the backend.");
        }

        Map<String, Object> body = new java.util.HashMap<>(Map.of(
                "model", model,
                // temperature 0 = deterministic: the same resume + job description
                // produces the same scores every time, instead of varying per run.
                "temperature", temperature,
                "max_completion_tokens", 4096,
                "messages", List.of(
                        Map.of("role", "system", "content", systemPrompt),
                        Map.of("role", "user", "content", userPrompt)
                )
        ));
        if (jsonMode) {
            body.put("response_format", Map.of("type", "json_object"));
        }
        // Reasoning models: keep internal reasoning brief so more of the token
        // budget goes to the actual JSON answer instead of hidden "thinking".
        if (isReasoningModel(model)) {
            body.put("reasoning_effort", "low");
        }

        String responseBody = restClient.post()
                .uri(apiUrl)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + apiKey)
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .retrieve()
                .body(String.class);

        try {
            JsonNode root = objectMapper.readTree(responseBody);
            String content = root.path("choices").get(0).path("message").path("content").asText();
            if (content == null || content.isBlank()) {
                throw new RuntimeException(
                        "The model returned an empty response. This can happen with reasoning " +
                        "models that run out of token budget before writing an answer — try again, " +
                        "or switch to a non-reasoning model.");
            }
            return content;
        } catch (RuntimeException e) {
            throw e;
        } catch (Exception e) {
            throw new RuntimeException("Failed to parse OpenAI response: " + e.getMessage(), e);
        }
    }

    /**
     * Heuristic: these model families expose visible "thinking" tokens that eat
     * into the completion budget unless reasoning effort is explicitly capped.
     */
    private boolean isReasoningModel(String modelName) {
        if (modelName == null) return false;
        String m = modelName.toLowerCase();
        return m.contains("gpt-oss") || m.contains("qwen3") || m.contains("deepseek-r1") || m.contains("qwq");
    }
}
