package com.openapi.mcp;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

record ServerConfig(
        String specLocation,
        String authType,
        String authToken,
        String authHeaderName,
        String authQueryParamName,
        List<String> includePaths,
        List<String> excludePaths,
        List<String> includeMethods,
        List<String> excludeMethods,
        List<String> includeTags,
        List<String> excludeTags,
        List<String> includeOperationIds,
        List<String> excludeOperationIds,
        int maxRequestsPerMinute,
        int maxResponseLength,
        int connectTimeoutSeconds,
        int requestTimeoutSeconds,
        String serverName,
        String serverVersion
) {

    private static final Pattern ENV_VAR_PATTERN = Pattern.compile("\\$\\{([A-Za-z_][A-Za-z0-9_]*)\\}");

    static ServerConfig fromArgs(String[] args) {
        String specLocation = null;
        String configFile = null;
        String authType = "none";
        String authToken = null;
        String authHeaderName = null;
        String authQueryParamName = null;
        String serverName = "openapi-mcp";
        String serverVersion = "1.0.0";
        int maxRequestsPerMinute = 60;
        int maxResponseLength = 50_000;
        int connectTimeoutSeconds = 10;
        int requestTimeoutSeconds = 30;

        for (int i = 0; i < args.length; i++) {
            switch (args[i]) {
                case "--spec" -> specLocation = nextArg(args, i++);
                case "--config" -> configFile = nextArg(args, i++);
                case "--auth-type" -> authType = nextArg(args, i++);
                case "--auth-token" -> authToken = nextArg(args, i++);
                case "--auth-header-name" -> authHeaderName = nextArg(args, i++);
                case "--auth-query-param" -> authQueryParamName = nextArg(args, i++);
                case "--server-name" -> serverName = nextArg(args, i++);
                case "--server-version" -> serverVersion = nextArg(args, i++);
                case "--max-requests-per-minute" -> maxRequestsPerMinute = Integer.parseInt(nextArg(args, i++));
                case "--max-response-length" -> maxResponseLength = Integer.parseInt(nextArg(args, i++));
                case "--connect-timeout" -> connectTimeoutSeconds = Integer.parseInt(nextArg(args, i++));
                case "--request-timeout" -> requestTimeoutSeconds = Integer.parseInt(nextArg(args, i++));
            }
        }

        if (configFile != null) {
            return fromJsonFile(configFile);
        }

        if (specLocation == null) {
            throw new IllegalArgumentException(
                    "Usage: java -jar openapi-mcp.jar --spec <spec-file-or-url> [options]\n" +
                    "       java -jar openapi-mcp.jar --config <config.json>");
        }

        return new ServerConfig(
                resolveEnvVars(specLocation),
                authType,
                authToken != null ? resolveEnvVars(authToken) : null,
                authHeaderName,
                authQueryParamName,
                List.of(), List.of(),
                List.of(), List.of(),
                List.of(), List.of(),
                List.of(), List.of(),
                maxRequestsPerMinute,
                maxResponseLength,
                connectTimeoutSeconds,
                requestTimeoutSeconds,
                serverName,
                serverVersion
        );
    }

    static ServerConfig fromJsonFile(String path) {
        try {
            ObjectMapper mapper = new ObjectMapper();
            String content = Files.readString(Path.of(path));
            content = resolveEnvVars(content);
            JsonNode root = mapper.readTree(content);

            return new ServerConfig(
                    requireText(root, "spec"),
                    text(root, "authType", "none"),
                    text(root, "authToken", null),
                    text(root, "authHeaderName", null),
                    text(root, "authQueryParam", null),
                    textList(root, "includePaths"),
                    textList(root, "excludePaths"),
                    textList(root, "includeMethods"),
                    textList(root, "excludeMethods"),
                    textList(root, "includeTags"),
                    textList(root, "excludeTags"),
                    textList(root, "includeOperationIds"),
                    textList(root, "excludeOperationIds"),
                    intVal(root, "maxRequestsPerMinute", 60),
                    intVal(root, "maxResponseLength", 50_000),
                    intVal(root, "connectTimeoutSeconds", 10),
                    intVal(root, "requestTimeoutSeconds", 30),
                    text(root, "serverName", "openapi-mcp"),
                    text(root, "serverVersion", "1.0.0")
            );
        } catch (IOException e) {
            throw new IllegalArgumentException("Failed to read config file: " + path, e);
        }
    }

    static String resolveEnvVars(String input) {
        if (input == null) return null;
        Matcher matcher = ENV_VAR_PATTERN.matcher(input);
        StringBuilder result = new StringBuilder();
        while (matcher.find()) {
            String varName = matcher.group(1);
            String value = System.getenv(varName);
            if (value == null) {
                throw new IllegalArgumentException("Environment variable not set: " + varName);
            }
            matcher.appendReplacement(result, Matcher.quoteReplacement(value));
        }
        matcher.appendTail(result);
        return result.toString();
    }

    private static String nextArg(String[] args, int i) {
        if (i + 1 >= args.length) {
            throw new IllegalArgumentException("Missing value for " + args[i]);
        }
        return args[i + 1];
    }

    private static String requireText(JsonNode root, String field) {
        JsonNode node = root.get(field);
        if (node == null || node.isNull()) {
            throw new IllegalArgumentException("Missing required config field: " + field);
        }
        return node.asText();
    }

    private static String text(JsonNode root, String field, String defaultValue) {
        JsonNode node = root.get(field);
        if (node == null || node.isNull()) return defaultValue;
        return node.asText();
    }

    private static int intVal(JsonNode root, String field, int defaultValue) {
        JsonNode node = root.get(field);
        if (node == null || node.isNull()) return defaultValue;
        return node.asInt(defaultValue);
    }

    private static List<String> textList(JsonNode root, String field) {
        JsonNode node = root.get(field);
        if (node == null || !node.isArray()) return List.of();
        return java.util.stream.StreamSupport.stream(node.spliterator(), false)
                .map(JsonNode::asText)
                .toList();
    }
}
