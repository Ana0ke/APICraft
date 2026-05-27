package com.apicraft.llm;

import com.apicraft.config.APICraftConfig;
import com.apicraft.model.ApiEndpoint;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Enhances OpenAPI spec using LLM to add descriptions, examples, and error codes.
 */
public class LLMEnhancer {

    private final APICraftConfig config;
    private final HttpClient httpClient;
    private final ObjectMapper mapper = new ObjectMapper();

    public LLMEnhancer(APICraftConfig config) {
        this.config = config;
        this.httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(30))
            .build();
    }

    /**
     * Enhance the OpenAPI spec using LLM.
     */
    public String enhance(String openApiSpec, List<ApiEndpoint> endpoints) throws Exception {
        // Build a summary of endpoints for the LLM prompt
        String endpointSummary = buildEndpointSummary(endpoints);

        String lang = "zh".equalsIgnoreCase(config.getLanguage()) ? "Chinese" : "English";

        String systemPrompt = """
            You are an API documentation expert. Your task is to enhance an OpenAPI 3.0 specification
            by adding missing descriptions, summaries, parameter examples, and response descriptions.

            Rules:
            1. Keep all existing structure and endpoints unchanged
            2. Add 'summary' and 'description' fields where they are missing
            3. Add 'example' values for request parameters and body fields
            4. Add meaningful response descriptions for common status codes (200, 400, 401, 403, 404, 500)
            5. Write all descriptions in %s
            6. Return ONLY the enhanced OpenAPI YAML, no extra text
            """.formatted(lang);

        String userPrompt = """
            Please enhance the following OpenAPI specification.
            Add descriptions, examples, and error responses where missing.

            Endpoints found:
            %s

            OpenAPI Spec:
            ```yaml
            %s
            ```
            """.formatted(endpointSummary, openApiSpec);

        return callLLM(systemPrompt, userPrompt);
    }

    private String buildEndpointSummary(List<ApiEndpoint> endpoints) {
        StringBuilder sb = new StringBuilder();
        for (ApiEndpoint ep : endpoints) {
            sb.append(String.format("- %s %s (%s)\n",
                ep.getHttpMethod(), ep.getPath(), ep.getOperationId()));
        }
        return sb.toString();
    }

    private String callLLM(String systemPrompt, String userPrompt) throws Exception {
        String url = config.getEffectiveBaseUrl() + "/chat/completions";
        String model = config.getEffectiveModel();

        Map<String, Object> requestBody = new HashMap<>();
        requestBody.put("model", model);
        requestBody.put("temperature", 0.3);
        requestBody.put("max_tokens", 4096);

        List<Map<String, String>> messages = new ArrayList<>();
        messages.add(Map.of("role", "system", "content", systemPrompt));
        messages.add(Map.of("role", "user", "content", userPrompt));
        requestBody.put("messages", messages);

        String jsonBody = mapper.writeValueAsString(requestBody);

        HttpRequest request = HttpRequest.newBuilder()
            .uri(URI.create(url))
            .header("Content-Type", "application/json")
            .header("Authorization", "Bearer " + config.getApiKey())
            .POST(HttpRequest.BodyPublishers.ofString(jsonBody))
            .timeout(Duration.ofMinutes(5))
            .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());

        if (response.statusCode() != 200) {
            throw new RuntimeException("LLM API call failed: " + response.statusCode()
                + " - " + response.body());
        }

        JsonNode root = mapper.readTree(response.body());
        String content = root.path("choices").path(0).path("message").path("content").asText();

        // Strip markdown code block if present
        content = content.trim();
        if (content.startsWith("```yaml")) {
            content = content.substring(7);
        } else if (content.startsWith("```")) {
            content = content.substring(3);
        }
        if (content.endsWith("```")) {
            content = content.substring(0, content.length() - 3);
        }

        return content.trim();
    }
}
