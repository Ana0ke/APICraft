package com.apicraft;

import com.apicraft.config.APICraftConfig;
import com.apicraft.generator.OpenAPIGenerator;
import com.apicraft.model.ApiEndpoint;
import com.apicraft.model.ApiEndpoint.ApiParameter;
import com.apicraft.model.ApiEndpoint.ApiResponse;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests for APICraft core functionality.
 */
class APICraftTest {

    @Test
    void testVersion() {
        assertNotNull(APICraft.VERSION);
        assertEquals("0.1.0", APICraft.VERSION);
    }

    @Test
    void testConfigDefaults() {
        APICraftConfig config = APICraftConfig.builder()
            .sourceDir(Path.of("."))
            .outputFile(Path.of("openapi.yaml"))
            .build();

        assertEquals("none", config.getLlmProvider());
        assertEquals("zh", config.getLanguage());
        assertEquals("yaml", config.getOutputFormat());
        assertFalse(config.isLlmEnabled());
    }

    @Test
    void testConfigEffectiveBaseUrl() {
        APICraftConfig openai = APICraftConfig.builder()
            .sourceDir(Path.of("."))
            .outputFile(Path.of("out.yaml"))
            .llmProvider("openai")
            .build();
        assertEquals("https://api.openai.com/v1", openai.getEffectiveBaseUrl());

        APICraftConfig deepseek = APICraftConfig.builder()
            .sourceDir(Path.of("."))
            .outputFile(Path.of("out.yaml"))
            .llmProvider("deepseek")
            .build();
        assertEquals("https://api.deepseek.com/v1", deepseek.getEffectiveBaseUrl());
    }

    @Test
    void testConfigEffectiveModel() {
        APICraftConfig openai = APICraftConfig.builder()
            .sourceDir(Path.of("."))
            .outputFile(Path.of("out.yaml"))
            .llmProvider("openai")
            .build();
        assertEquals("gpt-4o-mini", openai.getEffectiveModel());

        APICraftConfig deepseek = APICraftConfig.builder()
            .sourceDir(Path.of("."))
            .outputFile(Path.of("out.yaml"))
            .llmProvider("deepseek")
            .build();
        assertEquals("deepseek-chat", deepseek.getEffectiveModel());
    }

    @Test
    void testConfigLlmEnabled() {
        APICraftConfig withLlm = APICraftConfig.builder()
            .sourceDir(Path.of("."))
            .outputFile(Path.of("out.yaml"))
            .llmProvider("deepseek")
            .build();
        assertTrue(withLlm.isLlmEnabled());

        APICraftConfig withoutLlm = APICraftConfig.builder()
            .sourceDir(Path.of("."))
            .outputFile(Path.of("out.yaml"))
            .llmProvider("none")
            .build();
        assertFalse(withoutLlm.isLlmEnabled());
    }

    @Test
    void testApiEndpointBuilder() {
        ApiEndpoint endpoint = new ApiEndpoint();
        endpoint.setHttpMethod("GET");
        endpoint.setPath("/api/users/{id}");
        endpoint.setOperationId("getUserById");
        endpoint.setTag("User");

        ApiParameter param = new ApiParameter();
        param.setName("id");
        param.setIn("path");
        param.setRequired(true);
        param.setType("Long");
        endpoint.getParameters().add(param);

        endpoint.getResponses().add(new ApiResponse("200", "Success"));

        assertEquals("GET", endpoint.getHttpMethod());
        assertEquals("/api/users/{id}", endpoint.getPath());
        assertEquals(1, endpoint.getParameters().size());
        assertEquals("id", endpoint.getParameters().get(0).getName());
    }

    @Test
    void testOpenAPIGeneration(@TempDir Path tempDir) throws Exception {
        ApiEndpoint endpoint = new ApiEndpoint();
        endpoint.setHttpMethod("POST");
        endpoint.setPath("/api/users");
        endpoint.setOperationId("createUser");
        endpoint.setTag("User");
        endpoint.setSummary("Create a new user");

        ApiParameter param = new ApiParameter();
        param.setName("role");
        param.setIn("query");
        param.setRequired(false);
        param.setType("String");
        endpoint.getParameters().add(param);

        endpoint.getResponses().add(new ApiResponse("200", "Success"));

        APICraftConfig config = APICraftConfig.builder()
            .sourceDir(tempDir)
            .outputFile(tempDir.resolve("openapi.yaml"))
            .title("Test API")
            .apiVersion("1.0.0")
            .build();

        OpenAPIGenerator generator = new OpenAPIGenerator(config);
        String spec = generator.generate(List.of(endpoint));

        // Verify the spec contains expected elements
        assertTrue(spec.contains("openapi: 3.0.3"));
        assertTrue(spec.contains("/api/users"));
        assertTrue(spec.contains("post:"));
        assertTrue(spec.contains("createUser"));
        assertTrue(spec.contains("Test API"));
    }
}
