package com.openapi.mcp;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ToolNamingTest {

    @Test
    void deriveFromOperationId() {
        var naming = new ToolNaming();
        assertEquals("listPets", naming.derive("listPets", "GET", "/pets"));
    }

    @Test
    void deriveFromMethodAndPath() {
        var naming = new ToolNaming();
        assertEquals("get_pets", naming.derive(null, "GET", "/pets"));
    }

    @Test
    void deriveFromMethodAndPathWithParams() {
        var naming = new ToolNaming();
        assertEquals("get_pets_petId", naming.derive(null, "GET", "/pets/{petId}"));
    }

    @Test
    void sanitizeSpecialChars() {
        // Hyphens are valid in tool names [a-zA-Z0-9_-], dots are replaced with _
        assertEquals("get_special-chars", ToolNaming.sanitize("get.special-chars"));
    }

    @Test
    void sanitizeLeadingTrailingUnderscores() {
        assertEquals("test", ToolNaming.sanitize("__test__"));
    }

    @Test
    void sanitizeEmptyString() {
        assertEquals("unnamed", ToolNaming.sanitize("..."));
    }

    @Test
    void uniquenessEnforced() {
        var naming = new ToolNaming();
        assertEquals("listPets", naming.derive("listPets", "GET", "/pets"));
        assertEquals("listPets_2", naming.derive("listPets", "GET", "/pets"));
        assertEquals("listPets_3", naming.derive("listPets", "GET", "/pets"));
    }

    @Test
    void fromMethodAndPathWithDashes() {
        assertEquals("get_my_resources", ToolNaming.fromMethodAndPath("GET", "/my-resources"));
    }

    @Test
    void fromMethodAndPathDeep() {
        assertEquals("get_orgs_orgId_teams_teamId",
                ToolNaming.fromMethodAndPath("GET", "/orgs/{orgId}/teams/{teamId}"));
    }

    @Test
    void namesTruncatedToMaxLength() {
        var naming = new ToolNaming();
        String longId = "a".repeat(100);
        String result = naming.derive(longId, "GET", "/test");
        assertTrue(result.length() <= 64);
    }

    @Test
    void methodCaseLowered() {
        assertEquals("post_items", ToolNaming.fromMethodAndPath("POST", "/items"));
    }
}
