package com.apicraft.model;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Represents a single API endpoint extracted from source code.
 */
public class ApiEndpoint {

    private String httpMethod;
    private String path;
    private String operationId;
    private String methodName;
    private String className;
    private String summary;
    private String description;
    private String tag;
    private boolean deprecated;

    private List<ApiParameter> parameters = new ArrayList<>();
    private ApiBody requestBody;
    private ApiBody responseBody;
    private List<ApiResponse> responses = new ArrayList<>();

    // Getters and setters

    public String getHttpMethod() { return httpMethod; }
    public void setHttpMethod(String httpMethod) { this.httpMethod = httpMethod; }

    public String getPath() { return path; }
    public void setPath(String path) { this.path = path; }

    public String getOperationId() { return operationId; }
    public void setOperationId(String operationId) { this.operationId = operationId; }

    public String getMethodName() { return methodName; }
    public void setMethodName(String methodName) { this.methodName = methodName; }

    public String getClassName() { return className; }
    public void setClassName(String className) { this.className = className; }

    public String getSummary() { return summary; }
    public void setSummary(String summary) { this.summary = summary; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getTag() { return tag; }
    public void setTag(String tag) { this.tag = tag; }

    public boolean isDeprecated() { return deprecated; }
    public void setDeprecated(boolean deprecated) { this.deprecated = deprecated; }

    public List<ApiParameter> getParameters() { return parameters; }
    public void setParameters(List<ApiParameter> parameters) { this.parameters = parameters; }

    public ApiBody getRequestBody() { return requestBody; }
    public void setRequestBody(ApiBody requestBody) { this.requestBody = requestBody; }

    public ApiBody getResponseBody() { return responseBody; }
    public void setResponseBody(ApiBody responseBody) { this.responseBody = responseBody; }

    public List<ApiResponse> getResponses() { return responses; }
    public void setResponses(List<ApiResponse> responses) { this.responses = responses; }

    /**
     * Represents an API parameter (path, query, header).
     */
    public static class ApiParameter {
        private String name;
        private String in; // path, query, header, cookie
        private String description;
        private boolean required;
        private String type;
        private String defaultValue;

        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
        public String getIn() { return in; }
        public void setIn(String in) { this.in = in; }
        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }
        public boolean isRequired() { return required; }
        public void setRequired(boolean required) { this.required = required; }
        public String getType() { return type; }
        public void setType(String type) { this.type = type; }
        public String getDefaultValue() { return defaultValue; }
        public void setDefaultValue(String defaultValue) { this.defaultValue = defaultValue; }
    }

    /**
     * Represents a request/response body.
     */
    public static class ApiBody {
        private String typeName;
        private String description;
        private Map<String, ApiField> fields = new HashMap<>();
        private String example;

        public String getTypeName() { return typeName; }
        public void setTypeName(String typeName) { this.typeName = typeName; }
        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }
        public Map<String, ApiField> getFields() { return fields; }
        public void setFields(Map<String, ApiField> fields) { this.fields = fields; }
        public String getExample() { return example; }
        public void setExample(String example) { this.example = example; }
    }

    /**
     * Represents a field in a request/response body.
     */
    public static class ApiField {
        private String name;
        private String type;
        private String description;
        private boolean required;
        private String example;

        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
        public String getType() { return type; }
        public void setType(String type) { this.type = type; }
        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }
        public boolean isRequired() { return required; }
        public void setRequired(boolean required) { this.required = required; }
        public String getExample() { return example; }
        public void setExample(String example) { this.example = example; }
    }

    /**
     * Represents an API response.
     */
    public static class ApiResponse {
        private String statusCode;
        private String description;

        public ApiResponse() {}
        public ApiResponse(String statusCode, String description) {
            this.statusCode = statusCode;
            this.description = description;
        }

        public String getStatusCode() { return statusCode; }
        public void setStatusCode(String statusCode) { this.statusCode = statusCode; }
        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }
    }
}
