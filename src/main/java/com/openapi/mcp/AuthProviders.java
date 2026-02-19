package com.openapi.mcp;

import java.net.http.HttpRequest;
import java.util.Base64;

final class AuthProviders {

    private AuthProviders() {}

    static AuthProvider create(ServerConfig config) {
        return switch (config.authType().toLowerCase()) {
            case "bearer" -> bearer(requireToken(config));
            case "basic" -> basic(requireToken(config));
            case "api-key-header", "apikey-header" -> apiKeyHeader(
                    config.authHeaderName() != null ? config.authHeaderName() : "X-API-Key",
                    requireToken(config));
            case "api-key-query", "apikey-query" -> apiKeyQuery(
                    config.authQueryParamName() != null ? config.authQueryParamName() : "api_key",
                    requireToken(config));
            case "none" -> none();
            default -> throw new IllegalArgumentException("Unknown auth type: " + config.authType());
        };
    }

    static AuthProvider none() {
        return (builder, path) -> {};
    }

    static AuthProvider bearer(String token) {
        return (builder, path) -> builder.header("Authorization", "Bearer " + token);
    }

    static AuthProvider basic(String credentials) {
        String encoded = Base64.getEncoder().encodeToString(credentials.getBytes());
        return (builder, path) -> builder.header("Authorization", "Basic " + encoded);
    }

    static AuthProvider apiKeyHeader(String headerName, String apiKey) {
        return (builder, path) -> builder.header(headerName, apiKey);
    }

    static AuthProvider apiKeyQuery(String paramName, String apiKey) {
        return new QueryKeyAuthProvider(paramName, apiKey);
    }

    private static String requireToken(ServerConfig config) {
        if (config.authToken() == null || config.authToken().isBlank()) {
            throw new IllegalArgumentException("Auth type '" + config.authType() + "' requires --auth-token");
        }
        return config.authToken();
    }

    record QueryKeyAuthProvider(String paramName, String apiKey) implements AuthProvider {
        @Override
        public void apply(HttpRequest.Builder builder, String path) {
            // Query param auth is handled in RequestBuilder
        }
    }
}
