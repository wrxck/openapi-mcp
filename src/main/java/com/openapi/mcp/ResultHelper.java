package com.openapi.mcp;

import io.modelcontextprotocol.spec.McpSchema;
import io.modelcontextprotocol.spec.McpSchema.CallToolResult;

import java.util.List;

final class ResultHelper {

    private ResultHelper() {}

    static CallToolResult sanitizedResult(String responseBody, int maxLength) {
        String boundary = ContentSanitizer.generateBoundary();
        String sanitized = ContentSanitizer.sanitize(responseBody, boundary, maxLength);
        String securityContext = ContentSanitizer.buildSecurityContext(boundary);
        return new CallToolResult(List.of(
                new McpSchema.TextContent(securityContext),
                new McpSchema.TextContent(sanitized)), false);
    }

    static CallToolResult textResult(String text) {
        return new CallToolResult(List.of(new McpSchema.TextContent(text)), false);
    }

    static CallToolResult errorResult(String message) {
        return new CallToolResult(List.of(new McpSchema.TextContent(message)), true);
    }
}
