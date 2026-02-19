package com.openapi.mcp;

import io.modelcontextprotocol.spec.McpSchema.ToolAnnotations;
import io.swagger.v3.oas.models.PathItem;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ToolAnnotationMapperTest {

    @Test
    void getIsReadOnlyAndIdempotent() {
        ToolAnnotations ann = ToolAnnotationMapper.map(PathItem.HttpMethod.GET, "test");
        assertTrue(ann.readOnlyHint());
        assertFalse(ann.destructiveHint());
        assertTrue(ann.idempotentHint());
    }

    @Test
    void headIsReadOnlyAndIdempotent() {
        ToolAnnotations ann = ToolAnnotationMapper.map(PathItem.HttpMethod.HEAD, "test");
        assertTrue(ann.readOnlyHint());
        assertFalse(ann.destructiveHint());
        assertTrue(ann.idempotentHint());
    }

    @Test
    void optionsIsReadOnlyAndIdempotent() {
        ToolAnnotations ann = ToolAnnotationMapper.map(PathItem.HttpMethod.OPTIONS, "test");
        assertTrue(ann.readOnlyHint());
        assertTrue(ann.idempotentHint());
    }

    @Test
    void postIsNotReadOnlyNotIdempotent() {
        ToolAnnotations ann = ToolAnnotationMapper.map(PathItem.HttpMethod.POST, "test");
        assertFalse(ann.readOnlyHint());
        assertFalse(ann.destructiveHint());
        assertFalse(ann.idempotentHint());
    }

    @Test
    void putIsNotReadOnlyIsIdempotent() {
        ToolAnnotations ann = ToolAnnotationMapper.map(PathItem.HttpMethod.PUT, "test");
        assertFalse(ann.readOnlyHint());
        assertFalse(ann.destructiveHint());
        assertTrue(ann.idempotentHint());
    }

    @Test
    void patchIsNotReadOnlyNotIdempotent() {
        ToolAnnotations ann = ToolAnnotationMapper.map(PathItem.HttpMethod.PATCH, "test");
        assertFalse(ann.readOnlyHint());
        assertFalse(ann.destructiveHint());
        assertFalse(ann.idempotentHint());
    }

    @Test
    void deleteIsDestructiveAndIdempotent() {
        ToolAnnotations ann = ToolAnnotationMapper.map(PathItem.HttpMethod.DELETE, "test");
        assertFalse(ann.readOnlyHint());
        assertTrue(ann.destructiveHint());
        assertTrue(ann.idempotentHint());
    }

    @Test
    void descriptionPassedThrough() {
        ToolAnnotations ann = ToolAnnotationMapper.map(PathItem.HttpMethod.GET, "List all pets");
        assertEquals("List all pets", ann.title());
    }
}
