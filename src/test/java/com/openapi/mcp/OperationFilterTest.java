package com.openapi.mcp;

import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.PathItem;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class OperationFilterTest {

    private static ServerConfig configWith(List<String> includePaths, List<String> excludePaths,
                                            List<String> includeMethods, List<String> excludeMethods,
                                            List<String> includeTags, List<String> excludeTags,
                                            List<String> includeOpIds, List<String> excludeOpIds) {
        return new ServerConfig("test.yaml", "none", null, null, null,
                includePaths, excludePaths, includeMethods, excludeMethods,
                includeTags, excludeTags, includeOpIds, excludeOpIds,
                60, 50_000, 10, 30, "test", "1.0.0");
    }

    private static Operation op(String operationId, List<String> tags) {
        Operation op = new Operation();
        op.setOperationId(operationId);
        op.setTags(tags);
        return op;
    }

    @Test
    void noFiltersAcceptsAll() {
        var filter = new OperationFilter(configWith(
                List.of(), List.of(), List.of(), List.of(),
                List.of(), List.of(), List.of(), List.of()));

        assertTrue(filter.accepts("/pets", PathItem.HttpMethod.GET, op("listPets", List.of("pets"))));
        assertTrue(filter.accepts("/users", PathItem.HttpMethod.POST, op("createUser", List.of("users"))));
    }

    @Test
    void includePathsFilters() {
        var filter = new OperationFilter(configWith(
                List.of("/pets", "/pets/**"), List.of(), List.of(), List.of(),
                List.of(), List.of(), List.of(), List.of()));

        assertTrue(filter.accepts("/pets", PathItem.HttpMethod.GET, op("listPets", null)));
        assertTrue(filter.accepts("/pets/123", PathItem.HttpMethod.GET, op("getPet", null)));
        assertFalse(filter.accepts("/users", PathItem.HttpMethod.GET, op("listUsers", null)));
    }

    @Test
    void excludePathsFilters() {
        var filter = new OperationFilter(configWith(
                List.of(), List.of("/admin/**"), List.of(), List.of(),
                List.of(), List.of(), List.of(), List.of()));

        assertTrue(filter.accepts("/pets", PathItem.HttpMethod.GET, op("listPets", null)));
        assertFalse(filter.accepts("/admin/users", PathItem.HttpMethod.GET, op("adminUsers", null)));
    }

    @Test
    void includeMethodsFilters() {
        var filter = new OperationFilter(configWith(
                List.of(), List.of(), List.of("GET", "HEAD"), List.of(),
                List.of(), List.of(), List.of(), List.of()));

        assertTrue(filter.accepts("/pets", PathItem.HttpMethod.GET, op("listPets", null)));
        assertFalse(filter.accepts("/pets", PathItem.HttpMethod.POST, op("createPet", null)));
        assertFalse(filter.accepts("/pets", PathItem.HttpMethod.DELETE, op("deletePet", null)));
    }

    @Test
    void excludeMethodsFilters() {
        var filter = new OperationFilter(configWith(
                List.of(), List.of(), List.of(), List.of("DELETE"),
                List.of(), List.of(), List.of(), List.of()));

        assertTrue(filter.accepts("/pets", PathItem.HttpMethod.GET, op("listPets", null)));
        assertTrue(filter.accepts("/pets", PathItem.HttpMethod.POST, op("createPet", null)));
        assertFalse(filter.accepts("/pets/1", PathItem.HttpMethod.DELETE, op("deletePet", null)));
    }

    @Test
    void includeTagsFilters() {
        var filter = new OperationFilter(configWith(
                List.of(), List.of(), List.of(), List.of(),
                List.of("pets"), List.of(), List.of(), List.of()));

        assertTrue(filter.accepts("/pets", PathItem.HttpMethod.GET, op("listPets", List.of("pets"))));
        assertFalse(filter.accepts("/users", PathItem.HttpMethod.GET, op("listUsers", List.of("users"))));
        assertFalse(filter.accepts("/health", PathItem.HttpMethod.GET, op("health", null)));
    }

    @Test
    void excludeTagsFilters() {
        var filter = new OperationFilter(configWith(
                List.of(), List.of(), List.of(), List.of(),
                List.of(), List.of("admin"), List.of(), List.of()));

        assertTrue(filter.accepts("/pets", PathItem.HttpMethod.GET, op("listPets", List.of("pets"))));
        assertFalse(filter.accepts("/admin", PathItem.HttpMethod.GET, op("admin", List.of("admin"))));
    }

    @Test
    void includeOperationIdsFilters() {
        var filter = new OperationFilter(configWith(
                List.of(), List.of(), List.of(), List.of(),
                List.of(), List.of(), List.of("listPets", "getPetById"), List.of()));

        assertTrue(filter.accepts("/pets", PathItem.HttpMethod.GET, op("listPets", null)));
        assertTrue(filter.accepts("/pets/1", PathItem.HttpMethod.GET, op("getPetById", null)));
        assertFalse(filter.accepts("/pets", PathItem.HttpMethod.POST, op("createPet", null)));
    }

    @Test
    void excludeOperationIdsFilters() {
        var filter = new OperationFilter(configWith(
                List.of(), List.of(), List.of(), List.of(),
                List.of(), List.of(), List.of(), List.of("deletePet")));

        assertTrue(filter.accepts("/pets", PathItem.HttpMethod.GET, op("listPets", null)));
        assertFalse(filter.accepts("/pets/1", PathItem.HttpMethod.DELETE, op("deletePet", null)));
    }

    @Test
    void combinedFiltersUseAndLogic() {
        var filter = new OperationFilter(configWith(
                List.of("/pets", "/pets/**"), List.of(), List.of("GET"), List.of(),
                List.of(), List.of(), List.of(), List.of()));

        assertTrue(filter.accepts("/pets", PathItem.HttpMethod.GET, op("listPets", null)));
        assertFalse(filter.accepts("/pets", PathItem.HttpMethod.POST, op("createPet", null)));
        assertFalse(filter.accepts("/users", PathItem.HttpMethod.GET, op("listUsers", null)));
    }

    @Test
    void globPatternWildcard() {
        var pattern = OperationFilter.globToPattern("/api/*/items");
        assertTrue(pattern.matcher("/api/v1/items").matches());
        assertTrue(pattern.matcher("/api/v2/items").matches());
        assertFalse(pattern.matcher("/api/v1/sub/items").matches());
    }

    @Test
    void globPatternDoubleWildcard() {
        var pattern = OperationFilter.globToPattern("/api/**");
        assertTrue(pattern.matcher("/api/v1/items").matches());
        assertTrue(pattern.matcher("/api/v1/sub/items").matches());
        assertTrue(pattern.matcher("/api/anything").matches());
    }
}
