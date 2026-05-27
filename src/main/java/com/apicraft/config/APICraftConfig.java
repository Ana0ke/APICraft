package com.apicraft.config;

import java.nio.file.Path;
import java.util.Arrays;

/**
 * APICraft configuration.
 */
public class APICraftConfig {

    private final Path sourceDir;
    private final Path outputFile;
    private final String llmProvider;
    private final String apiKey;
    private final String model;
    private final String baseUrl;
    private final String language;
    private final String title;
    private final String apiVersion;
    private final String outputFormat;
    private final String[] packages;

    private APICraftConfig(Builder builder) {
        this.sourceDir = builder.sourceDir;
        this.outputFile = builder.outputFile;
        this.llmProvider = builder.llmProvider;
        this.apiKey = builder.apiKey;
        this.model = builder.model;
        this.baseUrl = builder.baseUrl;
        this.language = builder.language;
        this.title = builder.title;
        this.apiVersion = builder.apiVersion;
        this.outputFormat = builder.outputFormat;
        this.packages = builder.packages;
    }

    public Path getSourceDir() { return sourceDir; }
    public Path getOutputFile() { return outputFile; }
    public String getLlmProvider() { return llmProvider; }
    public String getApiKey() { return apiKey; }
    public String getModel() { return model; }
    public String getBaseUrl() { return baseUrl; }
    public String getLanguage() { return language; }
    public String getTitle() { return title; }
    public String getApiVersion() { return apiVersion; }
    public String getOutputFormat() { return outputFormat; }
    public String[] getPackages() { return packages; }

    /**
     * Get the LLM API base URL, with defaults per provider.
     */
    public String getEffectiveBaseUrl() {
        if (baseUrl != null && !baseUrl.isBlank()) {
            return baseUrl;
        }
        return switch (llmProvider.toLowerCase()) {
            case "openai" -> "https://api.openai.com/v1";
            case "deepseek" -> "https://api.deepseek.com/v1";
            case "qwen" -> "https://dashscope.aliyuncs.com/compatible-mode/v1";
            default -> baseUrl;
        };
    }

    /**
     * Get the effective model name, with defaults per provider.
     */
    public String getEffectiveModel() {
        if (model != null && !model.isBlank()) {
            return model;
        }
        return switch (llmProvider.toLowerCase()) {
            case "openai" -> "gpt-4o-mini";
            case "deepseek" -> "deepseek-chat";
            case "qwen" -> "qwen-plus";
            default -> "gpt-4o-mini";
        };
    }

    public boolean isLlmEnabled() {
        return llmProvider != null && !"none".equalsIgnoreCase(llmProvider);
    }

    public static Builder builder() {
        return new Builder();
    }

    public static class Builder {
        private Path sourceDir;
        private Path outputFile;
        private String llmProvider = "none";
        private String apiKey;
        private String model;
        private String baseUrl;
        private String language = "zh";
        private String title = "API Documentation";
        private String apiVersion = "1.0.0";
        private String outputFormat = "yaml";
        private String[] packages = new String[0];

        public Builder sourceDir(Path sourceDir) { this.sourceDir = sourceDir; return this; }
        public Builder outputFile(Path outputFile) { this.outputFile = outputFile; return this; }
        public Builder llmProvider(String llmProvider) { this.llmProvider = llmProvider; return this; }
        public Builder apiKey(String apiKey) { this.apiKey = apiKey; return this; }
        public Builder model(String model) { this.model = model; return this; }
        public Builder baseUrl(String baseUrl) { this.baseUrl = baseUrl; return this; }
        public Builder language(String language) { this.language = language; return this; }
        public Builder title(String title) { this.title = title; return this; }
        public Builder apiVersion(String apiVersion) { this.apiVersion = apiVersion; return this; }
        public Builder outputFormat(String outputFormat) { this.outputFormat = outputFormat; return this; }
        public Builder packages(String[] packages) { this.packages = packages; return this; }

        public APICraftConfig build() { return new APICraftConfig(this); }
    }
}
