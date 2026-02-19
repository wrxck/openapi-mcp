package com.openapi.mcp;

import org.junit.jupiter.api.Test;

import java.net.http.HttpRequest;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class AuthProvidersTest {

    private static ServerConfig config(String authType, String token, String headerName, String queryParam) {
        return new ServerConfig("test.yaml", authType, token, headerName, queryParam,
                List.of(), List.of(), List.of(), List.of(),
                List.of(), List.of(), List.of(), List.of(),
                60, 50_000, 10, 30, "test", "1.0.0");
    }

    @Test
    void noneProviderDoesNothing() {
        AuthProvider provider = AuthProviders.create(config("none", null, null, null));
        HttpRequest.Builder builder = HttpRequest.newBuilder().uri(java.net.URI.create("https://example.com"));
        provider.apply(builder, "/test");
        HttpRequest req = builder.GET().build();
        assertTrue(req.headers().map().isEmpty() || !req.headers().map().containsKey("Authorization"));
    }

    @Test
    void bearerProviderAddsHeader() {
        AuthProvider provider = AuthProviders.create(config("bearer", "my-token", null, null));
        HttpRequest.Builder builder = HttpRequest.newBuilder().uri(java.net.URI.create("https://example.com"));
        provider.apply(builder, "/test");
        HttpRequest req = builder.GET().build();
        assertEquals("Bearer my-token", req.headers().firstValue("Authorization").orElse(null));
    }

    @Test
    void basicProviderAddsEncodedHeader() {
        AuthProvider provider = AuthProviders.create(config("basic", "user:pass", null, null));
        HttpRequest.Builder builder = HttpRequest.newBuilder().uri(java.net.URI.create("https://example.com"));
        provider.apply(builder, "/test");
        HttpRequest req = builder.GET().build();
        String auth = req.headers().firstValue("Authorization").orElse("");
        assertTrue(auth.startsWith("Basic "));
    }

    @Test
    void apiKeyHeaderProvider() {
        AuthProvider provider = AuthProviders.create(config("api-key-header", "secret123", "X-API-Key", null));
        HttpRequest.Builder builder = HttpRequest.newBuilder().uri(java.net.URI.create("https://example.com"));
        provider.apply(builder, "/test");
        HttpRequest req = builder.GET().build();
        assertEquals("secret123", req.headers().firstValue("X-API-Key").orElse(null));
    }

    @Test
    void apiKeyHeaderDefaultName() {
        AuthProvider provider = AuthProviders.create(config("api-key-header", "key", null, null));
        HttpRequest.Builder builder = HttpRequest.newBuilder().uri(java.net.URI.create("https://example.com"));
        provider.apply(builder, "/test");
        HttpRequest req = builder.GET().build();
        assertEquals("key", req.headers().firstValue("X-API-Key").orElse(null));
    }

    @Test
    void apiKeyQueryProvider() {
        AuthProvider provider = AuthProviders.create(config("api-key-query", "qkey", null, "api_key"));
        assertTrue(provider instanceof AuthProviders.QueryKeyAuthProvider);
        AuthProviders.QueryKeyAuthProvider qp = (AuthProviders.QueryKeyAuthProvider) provider;
        assertEquals("api_key", qp.paramName());
        assertEquals("qkey", qp.apiKey());
    }

    @Test
    void unknownAuthTypeThrows() {
        assertThrows(IllegalArgumentException.class,
                () -> AuthProviders.create(config("oauth2", "token", null, null)));
    }

    @Test
    void bearerWithNoTokenThrows() {
        assertThrows(IllegalArgumentException.class,
                () -> AuthProviders.create(config("bearer", null, null, null)));
    }

    @Test
    void bearerWithBlankTokenThrows() {
        assertThrows(IllegalArgumentException.class,
                () -> AuthProviders.create(config("bearer", "  ", null, null)));
    }
}
