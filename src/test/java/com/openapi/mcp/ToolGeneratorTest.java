package com.openapi.mcp;

import io.modelcontextprotocol.server.McpServerFeatures.SyncToolSpecification;
import io.swagger.v3.oas.models.OpenAPI;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ToolGeneratorTest {

    private static final String PETSTORE_SPEC = "src/test/resources/specs/petstore.yaml";
    private static final String COMPLEX_SPEC = "src/test/resources/specs/complex-schemas.yaml";
    private static final String EDGE_SPEC = "src/test/resources/specs/edge-cases.yaml";

    private ServerConfig defaultConfig() {
        return new ServerConfig(PETSTORE_SPEC, "none", null, null, null,
                List.of(), List.of(), List.of(), List.of(),
                List.of(), List.of(), List.of(), List.of(),
                60, 50_000, 10, 30, "test", "1.0.0");
    }

    private List<SyncToolSpecification> generateTools(String specPath, ServerConfig config) {
        OpenAPI openAPI = SpecLoader.load(specPath);
        OperationFilter filter = new OperationFilter(config);
        RequestBuilder rb = new RequestBuilder("https://example.com", AuthProviders.none(), 10, 30);
        HttpApiClient client = new HttpApiClient(rb, new RateLimiter(100), 10, 50_000);
        ToolGenerator generator = new ToolGenerator(filter, client);
        return generator.generate(openAPI);
    }

    @Test
    void generatesPetstoreTools() {
        List<SyncToolSpecification> tools = generateTools(PETSTORE_SPEC, defaultConfig());
        assertEquals(7, tools.size());

        var names = tools.stream().map(t -> t.tool().name()).toList();
        assertTrue(names.contains("listPets"));
        assertTrue(names.contains("createPet"));
        assertTrue(names.contains("getPetById"));
        assertTrue(names.contains("updatePet"));
        assertTrue(names.contains("deletePet"));
        assertTrue(names.contains("listPetToys"));
        assertTrue(names.contains("getInventory"));
    }

    @Test
    void petstoreToolDescriptions() {
        List<SyncToolSpecification> tools = generateTools(PETSTORE_SPEC, defaultConfig());
        var listPets = tools.stream().filter(t -> t.tool().name().equals("listPets")).findFirst().orElseThrow();
        assertEquals("List all pets", listPets.tool().description());
    }

    @Test
    void petstoreToolAnnotations() {
        List<SyncToolSpecification> tools = generateTools(PETSTORE_SPEC, defaultConfig());

        var listPets = tools.stream().filter(t -> t.tool().name().equals("listPets")).findFirst().orElseThrow();
        assertTrue(listPets.tool().annotations().readOnlyHint());
        assertFalse(listPets.tool().annotations().destructiveHint());

        var deletePet = tools.stream().filter(t -> t.tool().name().equals("deletePet")).findFirst().orElseThrow();
        assertTrue(deletePet.tool().annotations().destructiveHint());
        assertFalse(deletePet.tool().annotations().readOnlyHint());

        var createPet = tools.stream().filter(t -> t.tool().name().equals("createPet")).findFirst().orElseThrow();
        assertFalse(createPet.tool().annotations().readOnlyHint());
        assertFalse(createPet.tool().annotations().destructiveHint());
        assertFalse(createPet.tool().annotations().idempotentHint());
    }

    @Test
    void petstoreInputSchemas() {
        List<SyncToolSpecification> tools = generateTools(PETSTORE_SPEC, defaultConfig());

        var getPetById = tools.stream().filter(t -> t.tool().name().equals("getPetById")).findFirst().orElseThrow();
        var schema = getPetById.tool().inputSchema();
        assertNotNull(schema.properties());
        assertTrue(schema.properties().containsKey("petId"));
        assertNotNull(schema.required());
        assertTrue(schema.required().contains("petId"));
    }

    @Test
    void generatesComplexSchemaTools() {
        var config = new ServerConfig(COMPLEX_SPEC, "none", null, null, null,
                List.of(), List.of(), List.of(), List.of(),
                List.of(), List.of(), List.of(), List.of(),
                60, 50_000, 10, 30, "test", "1.0.0");

        List<SyncToolSpecification> tools = generateTools(COMPLEX_SPEC, config);
        assertTrue(tools.size() >= 5);

        var names = tools.stream().map(t -> t.tool().name()).toList();
        assertTrue(names.contains("allOfExample"));
        assertTrue(names.contains("oneOfExample"));
        assertTrue(names.contains("nestedObjects"));
        assertTrue(names.contains("enumFormats"));
        assertTrue(names.contains("arrayItems"));
    }

    @Test
    void generatesEdgeCaseTools() {
        var config = new ServerConfig(EDGE_SPEC, "none", null, null, null,
                List.of(), List.of(), List.of(), List.of(),
                List.of(), List.of(), List.of(), List.of(),
                60, 50_000, 10, 30, "test", "1.0.0");

        List<SyncToolSpecification> tools = generateTools(EDGE_SPEC, config);
        assertTrue(tools.size() >= 5);

        var names = tools.stream().map(t -> t.tool().name()).toList();
        assertTrue(names.contains("getTeamMember"));
        assertTrue(names.contains("mixedParams"));
        assertTrue(names.contains("formUpload"));
        assertTrue(names.contains("nonObjectBody"));
        assertTrue(names.contains("get_special-chars"));
    }

    @Test
    void filteringReducesToolCount() {
        var config = new ServerConfig(PETSTORE_SPEC, "none", null, null, null,
                List.of(), List.of(), List.of("GET"), List.of(),
                List.of(), List.of(), List.of(), List.of(),
                60, 50_000, 10, 30, "test", "1.0.0");

        List<SyncToolSpecification> tools = generateTools(PETSTORE_SPEC, config);
        assertEquals(4, tools.size());
        assertTrue(tools.stream().allMatch(t -> t.tool().annotations().readOnlyHint()));
    }

    @Test
    void tagFilteringWorks() {
        var config = new ServerConfig(PETSTORE_SPEC, "none", null, null, null,
                List.of(), List.of(), List.of(), List.of(),
                List.of("pets"), List.of(), List.of(), List.of(),
                60, 50_000, 10, 30, "test", "1.0.0");

        List<SyncToolSpecification> tools = generateTools(PETSTORE_SPEC, config);
        assertEquals(5, tools.size());
        var names = tools.stream().map(t -> t.tool().name()).toList();
        assertFalse(names.contains("listPetToys"));
        assertFalse(names.contains("getInventory"));
    }

    @Test
    void toolsHaveCallHandlers() {
        List<SyncToolSpecification> tools = generateTools(PETSTORE_SPEC, defaultConfig());
        for (SyncToolSpecification tool : tools) {
            assertNotNull(tool.callHandler());
        }
    }

    @Test
    void nonObjectBodyWrappedAsBodyParam() {
        var config = new ServerConfig(EDGE_SPEC, "none", null, null, null,
                List.of(), List.of(), List.of(), List.of(),
                List.of(), List.of(), List.of("nonObjectBody"), List.of(),
                60, 50_000, 10, 30, "test", "1.0.0");

        List<SyncToolSpecification> tools = generateTools(EDGE_SPEC, config);
        assertEquals(1, tools.size());
        var schema = tools.get(0).tool().inputSchema();
        assertTrue(schema.properties().containsKey("body"));
    }
}
