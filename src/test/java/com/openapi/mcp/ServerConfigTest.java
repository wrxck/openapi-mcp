package com.openapi.mcp;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ServerConfigTest {

    @Test
    void parseMinimalArgs() {
        ServerConfig config = ServerConfig.fromArgs(new String[]{"--spec", "petstore.yaml"});
        assertEquals("petstore.yaml", config.specLocation());
        assertEquals("none", config.authType());
        assertNull(config.authToken());
        assertEquals(60, config.maxRequestsPerMinute());
        assertEquals(50_000, config.maxResponseLength());
        assertEquals("openapi-mcp", config.serverName());
        assertEquals("1.0.0", config.serverVersion());
    }

    @Test
    void parseFullArgs() {
        ServerConfig config = ServerConfig.fromArgs(new String[]{
                "--spec", "https://api.example.com/spec.json",
                "--auth-type", "bearer",
                "--auth-token", "my-token",
                "--server-name", "my-server",
                "--server-version", "2.0.0",
                "--max-requests-per-minute", "30",
                "--max-response-length", "10000",
                "--connect-timeout", "5",
                "--request-timeout", "15"
        });
        assertEquals("https://api.example.com/spec.json", config.specLocation());
        assertEquals("bearer", config.authType());
        assertEquals("my-token", config.authToken());
        assertEquals("my-server", config.serverName());
        assertEquals("2.0.0", config.serverVersion());
        assertEquals(30, config.maxRequestsPerMinute());
        assertEquals(10000, config.maxResponseLength());
        assertEquals(5, config.connectTimeoutSeconds());
        assertEquals(15, config.requestTimeoutSeconds());
    }

    @Test
    void noArgsThrows() {
        assertThrows(IllegalArgumentException.class, () -> ServerConfig.fromArgs(new String[]{}));
    }

    @Test
    void resolveEnvVarsWithKnownVar() {
        String path = System.getenv("PATH");
        assertNotNull(path);
        String result = ServerConfig.resolveEnvVars("prefix-${PATH}-suffix");
        assertEquals("prefix-" + path + "-suffix", result);
    }

    @Test
    void resolveEnvVarsNoVars() {
        assertEquals("plain text", ServerConfig.resolveEnvVars("plain text"));
    }

    @Test
    void resolveEnvVarsMissingVarThrows() {
        assertThrows(IllegalArgumentException.class,
                () -> ServerConfig.resolveEnvVars("${NONEXISTENT_VAR_12345}"));
    }

    @Test
    void resolveEnvVarsNull() {
        assertNull(ServerConfig.resolveEnvVars(null));
    }

    @Test
    void fromJsonFile() throws Exception {
        var tempFile = java.nio.file.Files.createTempFile("config", ".json");
        java.nio.file.Files.writeString(tempFile, """
                {
                    "spec": "petstore.yaml",
                    "authType": "bearer",
                    "authToken": "test-token",
                    "includeMethods": ["GET", "POST"],
                    "excludeTags": ["admin"],
                    "maxRequestsPerMinute": 100
                }
                """);
        try {
            ServerConfig config = ServerConfig.fromJsonFile(tempFile.toString());
            assertEquals("petstore.yaml", config.specLocation());
            assertEquals("bearer", config.authType());
            assertEquals("test-token", config.authToken());
            assertEquals(java.util.List.of("GET", "POST"), config.includeMethods());
            assertEquals(java.util.List.of("admin"), config.excludeTags());
            assertEquals(100, config.maxRequestsPerMinute());
        } finally {
            java.nio.file.Files.deleteIfExists(tempFile);
        }
    }

    @Test
    void fromJsonFileMissingSpecThrows() throws Exception {
        var tempFile = java.nio.file.Files.createTempFile("config", ".json");
        java.nio.file.Files.writeString(tempFile, """
                { "authType": "none" }
                """);
        try {
            assertThrows(IllegalArgumentException.class,
                    () -> ServerConfig.fromJsonFile(tempFile.toString()));
        } finally {
            java.nio.file.Files.deleteIfExists(tempFile);
        }
    }

    @Test
    void fromJsonFileNotFoundThrows() {
        assertThrows(IllegalArgumentException.class,
                () -> ServerConfig.fromJsonFile("/nonexistent/config.json"));
    }

    @Test
    void defaultFilterListsAreEmpty() {
        ServerConfig config = ServerConfig.fromArgs(new String[]{"--spec", "test.yaml"});
        assertTrue(config.includePaths().isEmpty());
        assertTrue(config.excludePaths().isEmpty());
        assertTrue(config.includeMethods().isEmpty());
        assertTrue(config.excludeMethods().isEmpty());
        assertTrue(config.includeTags().isEmpty());
        assertTrue(config.excludeTags().isEmpty());
        assertTrue(config.includeOperationIds().isEmpty());
        assertTrue(config.excludeOperationIds().isEmpty());
    }
}
