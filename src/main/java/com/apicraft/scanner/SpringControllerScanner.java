package com.apicraft.scanner;

import com.apicraft.config.APICraftConfig;
import com.apicraft.model.ApiEndpoint;
import com.apicraft.model.ApiEndpoint.ApiParameter;
import com.apicraft.model.ApiEndpoint.ApiBody;
import com.apicraft.model.ApiEndpoint.ApiResponse;
import com.github.javaparser.JavaParser;
import com.github.javaparser.ast.CompilationUnit;
import com.github.javaparser.ast.body.ClassOrInterfaceDeclaration;
import com.github.javaparser.ast.body.MethodDeclaration;
import com.github.javaparser.ast.expr.AnnotationExpr;
import com.github.javaparser.ast.expr.MemberValuePair;
import com.github.javaparser.ast.expr.NormalAnnotationExpr;
import com.github.javaparser.ast.expr.SingleMemberAnnotationExpr;

import java.io.IOException;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Scans Java source files for Spring Controller endpoints.
 */
public class SpringControllerScanner {

    private final APICraftConfig config;
    private final JavaParser parser = new JavaParser();

    public SpringControllerScanner(APICraftConfig config) {
        this.config = config;
    }

    /**
     * Scan the source directory and extract all API endpoints.
     */
    public List<ApiEndpoint> scan() throws IOException {
        List<ApiEndpoint> endpoints = new ArrayList<>();
        List<Path> javaFiles = findJavaFiles(config.getSourceDir());

        for (Path file : javaFiles) {
            try {
                CompilationUnit cu = parser.parse(file).getResult().orElse(null);
                if (cu == null) continue;

                Optional<ClassOrInterfaceDeclaration> classOpt =
                    cu.findFirst(ClassOrInterfaceDeclaration.class);

                if (classOpt.isEmpty()) continue;

                ClassOrInterfaceDeclaration clazz = classOpt.get();

                // Check if it's a Spring Controller
                if (!isController(clazz)) continue;

                String classPathPrefix = getClassRequestMapping(clazz);
                String tag = extractTag(clazz);

                // Process each method
                for (MethodDeclaration method : clazz.getMethods()) {
                    List<ApiEndpoint> methodEndpoints = extractEndpoints(method, classPathPrefix, tag);
                    endpoints.addAll(methodEndpoints);
                }

            } catch (Exception e) {
                System.err.println("Warning: Failed to parse " + file + ": " + e.getMessage());
            }
        }

        return endpoints;
    }

    private boolean isController(ClassOrInterfaceDeclaration clazz) {
        return clazz.getAnnotations().stream().anyMatch(a -> {
            String name = a.getNameAsString();
            return name.equals("RestController") || name.equals("Controller")
                || name.equals("FeignClient");
        });
    }

    private String getClassRequestMapping(ClassOrInterfaceDeclaration clazz) {
        for (AnnotationExpr ann : clazz.getAnnotations()) {
            String name = ann.getNameAsString();
            if (name.equals("RequestMapping") || name.equals("FeignClient")) {
                return extractAnnotationValue(ann);
            }
        }
        return "";
    }

    private String extractTag(ClassOrInterfaceDeclaration clazz) {
        // Use @Tag annotation if present, otherwise derive from class name
        for (AnnotationExpr ann : clazz.getAnnotations()) {
            if (ann.getNameAsString().equals("Tag")) {
                String value = extractAnnotationValue(ann);
                if (value != null && !value.isEmpty()) return value;
            }
        }
        // Derive from class name: UserController -> 用户
        String className = clazz.getNameAsString();
        if (className.endsWith("Controller")) {
            return className.substring(0, className.length() - "Controller".length());
        }
        return className;
    }

    private List<ApiEndpoint> extractEndpoints(MethodDeclaration method,
                                                String classPathPrefix, String tag) {
        List<ApiEndpoint> endpoints = new ArrayList<>();

        for (AnnotationExpr ann : method.getAnnotations()) {
            String annName = ann.getNameAsString();
            String httpMethod = mapAnnotationToMethod(annName);

            if (httpMethod != null) {
                ApiEndpoint endpoint = new ApiEndpoint();
                endpoint.setHttpMethod(httpMethod);
                endpoint.setPath(classPathPrefix + extractAnnotationValue(ann));
                endpoint.setOperationId(method.getNameAsString());
                endpoint.setMethodName(method.getNameAsString());
                endpoint.setTag(tag);
                endpoint.setDeprecated(method.isAnnotationPresent("Deprecated"));

                // Extract parameters
                method.getParameters().forEach(param -> {
                    ApiParameter apiParam = new ApiParameter();
                    apiParam.setName(param.getNameAsString());

                    // Determine parameter location
                    if (param.isAnnotationPresent("PathVariable")) {
                        apiParam.setIn("path");
                        apiParam.setRequired(true);
                    } else if (param.isAnnotationPresent("RequestParam")) {
                        apiParam.setIn("query");
                        apiParam.setRequired(isRequired(param, "RequestParam"));
                    } else if (param.isAnnotationPresent("RequestHeader")) {
                        apiParam.setIn("header");
                    } else if (param.isAnnotationPresent("RequestBody")) {
                        apiParam.setIn("body");
                        apiParam.setRequired(true);
                        // Create request body
                        ApiBody body = new ApiBody();
                        param.getType().ifPresent(t -> body.setTypeName(t.toString()));
                        endpoint.setRequestBody(body);
                    }

                    // Extract type
                    param.getType().ifPresent(t -> apiParam.setType(t.toString()));

                    // Extract description from @RequestParam(value="xxx")
                    String desc = extractParamDescription(param);
                    if (desc != null) apiParam.setDescription(desc);

                    if (!"body".equals(apiParam.getIn())) {
                        endpoint.getParameters().add(apiParam);
                    }
                });

                // Extract return type as response body
                method.getType().ifPresent(type -> {
                    if (!type.isVoidType()) {
                        ApiBody body = new ApiBody();
                        body.setTypeName(type.toString());
                        endpoint.setResponseBody(body);
                    }
                });

                // Default responses
                endpoint.getResponses().add(new ApiResponse("200", "Success"));

                endpoints.add(endpoint);
            }
        }

        return endpoints;
    }

    private String mapAnnotationToMethod(String annotationName) {
        return switch (annotationName) {
            case "GetMapping" -> "GET";
            case "PostMapping" -> "POST";
            case "PutMapping" -> "PUT";
            case "DeleteMapping" -> "DELETE";
            case "PatchMapping" -> "PATCH";
            case "RequestMapping" -> null; // Handled separately
            default -> null;
        };
    }

    private String extractAnnotationValue(AnnotationExpr ann) {
        if (ann instanceof SingleMemberAnnotationExpr single) {
            return removeQuotes(single.getMemberValue().toString());
        }
        if (ann instanceof NormalAnnotationExpr normal) {
            for (MemberValuePair pair : normal.getPairs()) {
                if (pair.getNameAsString().equals("value") || pair.getNameAsString().equals("path")) {
                    return removeQuotes(pair.getValue().toString());
                }
            }
        }
        return "";
    }

    private boolean isRequired(com.github.javaparser.ast.body.Parameter param, String annotationName) {
        for (AnnotationExpr ann : param.getAnnotations()) {
            if (ann.getNameAsString().equals(annotationName) && ann instanceof NormalAnnotationExpr normal) {
                for (MemberValuePair pair : normal.getPairs()) {
                    if (pair.getNameAsString().equals("required")) {
                        return pair.getValue().toString().equals("true");
                    }
                }
            }
        }
        return true; // Default required in Spring
    }

    private String extractParamDescription(com.github.javaparser.ast.body.Parameter param) {
        for (AnnotationExpr ann : param.getAnnotations()) {
            if (ann instanceof NormalAnnotationExpr normal) {
                for (MemberValuePair pair : normal.getPairs()) {
                    if (pair.getNameAsString().equals("name") || pair.getNameAsString().equals("value")) {
                        return removeQuotes(pair.getValue().toString());
                    }
                }
            }
        }
        return null;
    }

    private String removeQuotes(String s) {
        if (s != null && s.length() >= 2 &&
            ((s.startsWith("\"") && s.endsWith("\"")))) {
            return s.substring(1, s.length() - 1);
        }
        return s;
    }

    private List<Path> findJavaFiles(Path dir) throws IOException {
        List<Path> files = new ArrayList<>();
        Files.walkFileTree(dir, new SimpleFileVisitor<>() {
            @Override
            public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) {
                if (file.toString().endsWith(".java")) {
                    files.add(file);
                }
                return FileVisitResult.CONTINUE;
            }
        });
        return files;
    }
}
