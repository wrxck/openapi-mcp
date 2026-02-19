package com.openapi.mcp;

import io.modelcontextprotocol.spec.McpSchema;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ResultHelperTest {

    @Test
    void sanitizedResultContainsSecurityContextAndContent() {
        McpSchema.CallToolResult result = ResultHelper.sanitizedResult("{\"data\": 1}", 50_000);
        assertFalse(result.isError());
        assertEquals(2, result.content().size());

        McpSchema.TextContent secCtx = (McpSchema.TextContent) result.content().get(0);
        assertTrue(secCtx.text().contains("UNTRUSTED"));

        McpSchema.TextContent body = (McpSchema.TextContent) result.content().get(1);
        assertTrue(body.text().contains("{\"data\": 1}"));
    }

    @Test
    void textResultReturnsPlainText() {
        McpSchema.CallToolResult result = ResultHelper.textResult("hello");
        assertFalse(result.isError());
        assertEquals(1, result.content().size());
        assertEquals("hello", ((McpSchema.TextContent) result.content().get(0)).text());
    }

    @Test
    void errorResultIsMarkedAsError() {
        McpSchema.CallToolResult result = ResultHelper.errorResult("something failed");
        assertTrue(result.isError());
        assertEquals(1, result.content().size());
        assertEquals("something failed", ((McpSchema.TextContent) result.content().get(0)).text());
    }

    @Test
    void sanitizedResultTruncatesLongContent() {
        String longContent = "x".repeat(100_000);
        McpSchema.CallToolResult result = ResultHelper.sanitizedResult(longContent, 50_000);
        McpSchema.TextContent body = (McpSchema.TextContent) result.content().get(1);
        assertTrue(body.text().contains("[truncated at 50000 chars]"));
    }
}
