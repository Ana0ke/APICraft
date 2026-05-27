package com.apicraft;

import com.apicraft.config.APICraftConfig;
import com.apicraft.generator.OpenAPIGenerator;
import com.apicraft.llm.LLMEnhancer;
import com.apicraft.model.ApiEndpoint;
import com.apicraft.scanner.SpringControllerScanner;
import picocli.CommandLine;
import picocli.CommandLine.Command;
import picocli.CommandLine.Option;

import java.io.File;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.Callable;

/**
 * APICraft CLI entry point.
 */
@Command(
    name = "apicraft",
    mixinStandardHelpOptions = true,
    version = "APICraft " + APICraft.VERSION,
    description = "✨ AI-driven API documentation generator for Java",
    subcommands = {APICraftCLI.ScanCommand.class}
)
public class APICraftCLI implements Callable<Integer> {

    @Override
    public Integer call() {
        System.out.println("Use 'apicraft scan --help' for usage.");
        return 0;
    }

    @Command(
        name = "scan",
        description = "Scan Java source code and generate OpenAPI spec",
        mixinStandardHelpOptions = true
    )
    static class ScanCommand implements Callable<Integer> {

        @Option(names = {"-s", "--source"}, description = "Source directory to scan",
                required = true)
        File sourceDir;

        @Option(names = {"-o", "--output"}, description = "Output file path",
                defaultValue = "openapi.yaml")
        File outputFile;

        @Option(names = {"--llm"}, description = "LLM provider: openai, deepseek, qwen, none",
                defaultValue = "none")
        String llmProvider;

        @Option(names = {"--api-key"}, description = "LLM API key")
        String apiKey;

        @Option(names = {"--model"}, description = "LLM model name")
        String model;

        @Option(names = {"--base-url"}, description = "LLM API base URL (for custom providers)")
        String baseUrl;

        @Option(names = {"--lang"}, description = "Output language: zh, en", defaultValue = "zh")
        String language;

        @Option(names = {"--title"}, description = "API title", defaultValue = "API Documentation")
        String title;

        @Option(names = {"--api-version"}, description = "API version", defaultValue = "1.0.0")
        String apiVersion;

        @Option(names = {"--format"}, description = "Output format: yaml, json", defaultValue = "yaml")
        String format;

        @Option(names = {"-p", "--package"}, description = "Packages to scan (comma-separated)")
        String packages;

        @Override
        public Integer call() throws Exception {
            System.out.println("✨ APICraft v" + APICraft.VERSION);
            System.out.println("   Source:  " + sourceDir.getAbsolutePath());
            System.out.println("   Output:  " + outputFile.getAbsolutePath());
            System.out.println("   LLM:     " + llmProvider);
            System.out.println("   Language: " + language);
            System.out.println();

            // Build config
            APICraftConfig config = APICraftConfig.builder()
                .sourceDir(sourceDir.toPath())
                .outputFile(outputFile.toPath())
                .llmProvider(llmProvider)
                .apiKey(apiKey)
                .model(model)
                .baseUrl(baseUrl)
                .language(language)
                .title(title)
                .apiVersion(apiVersion)
                .outputFormat(format)
                .packages(packages != null ? packages.split(",") : new String[0])
                .build();

            // Step 1: Scan
            System.out.println("🔍 Scanning source code...");
            SpringControllerScanner scanner = new SpringControllerScanner(config);
            List<ApiEndpoint> endpoints = scanner.scan();

            if (endpoints.isEmpty()) {
                System.out.println("⚠️  No API endpoints found. Make sure the source directory contains Spring Controllers.");
                return 1;
            }
            System.out.println("   Found " + endpoints.size() + " endpoint(s)");

            // Step 2: Generate OpenAPI spec
            System.out.println("📄 Generating OpenAPI spec...");
            OpenAPIGenerator generator = new OpenAPIGenerator(config);
            String openApiSpec = generator.generate(endpoints);

            // Step 3: LLM Enhancement (optional)
            if (!"none".equalsIgnoreCase(llmProvider)) {
                System.out.println("🧠 Enhancing with " + llmProvider + "...");
                LLMEnhancer enhancer = new LLMEnhancer(config);
                openApiSpec = enhancer.enhance(openApiSpec, endpoints);
                System.out.println("   ✅ LLM enhancement complete");
            } else {
                System.out.println("   💡 Use --llm openai/deepseek/qwen to auto-fill descriptions");
            }

            // Step 4: Write output
            generator.writeOutput(openApiSpec, config);
            System.out.println();
            System.out.println("✨ Done! API docs saved to: " + outputFile.getAbsolutePath());

            return 0;
        }
    }

    public static void main(String[] args) {
        int exitCode = new CommandLine(new APICraftCLI()).execute(args);
        System.exit(exitCode);
    }
}
