package com.openapi.mcp;

import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.ObjectSchema;
import io.swagger.v3.oas.models.media.StringSchema;
import io.swagger.v3.oas.models.parameters.Parameter;
import io.swagger.v3.oas.models.parameters.RequestBody;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class InputSchemaBuilderTest {

    @Test
    void buildWithNoParamsOrBody() {
        Map<String, Object> schema = InputSchemaBuilder.build(null, null);
        assertEquals("object", schema.get("type"));
        assertFalse(schema.containsKey("properties"));
        assertFalse(schema.containsKey("required"));
    }

    @Test
    void buildWithQueryParams() {
        Parameter p1 = new Parameter()
                .name("limit")
                .in("query")
                .description("Max results")
                .required(false)
                .schema(new io.swagger.v3.oas.models.media.IntegerSchema());

        Parameter p2 = new Parameter()
                .name("query")
                .in("query")
                .description("Search term")
                .required(true)
                .schema(new StringSchema());

        Map<String, Object> schema = InputSchemaBuilder.build(List.of(p1, p2), null);
        assertEquals("object", schema.get("type"));

        @SuppressWarnings("unchecked")
        Map<String, Object> props = (Map<String, Object>) schema.get("properties");
        assertEquals(2, props.size());
        assertTrue(props.containsKey("limit"));
        assertTrue(props.containsKey("query"));

        @SuppressWarnings("unchecked")
        List<String> required = (List<String>) schema.get("required");
        assertEquals(List.of("query"), required);
    }

    @Test
    void buildWithPathParam() {
        Parameter p = new Parameter()
                .name("petId")
                .in("path")
                .required(true)
                .schema(new io.swagger.v3.oas.models.media.IntegerSchema());

        Map<String, Object> schema = InputSchemaBuilder.build(List.of(p), null);

        @SuppressWarnings("unchecked")
        Map<String, Object> props = (Map<String, Object>) schema.get("properties");

        @SuppressWarnings("unchecked")
        Map<String, Object> petIdSchema = (Map<String, Object>) props.get("petId");
        assertTrue(petIdSchema.get("description").toString().contains("path parameter"));

        @SuppressWarnings("unchecked")
        List<String> required = (List<String>) schema.get("required");
        assertTrue(required.contains("petId"));
    }

    @Test
    void buildWithObjectRequestBody() {
        ObjectSchema bodySchema = new ObjectSchema();
        bodySchema.addProperty("name", new StringSchema());
        bodySchema.addProperty("tag", new StringSchema());
        bodySchema.setRequired(List.of("name"));

        RequestBody rb = new RequestBody()
                .required(true)
                .content(new Content().addMediaType("application/json",
                        new MediaType().schema(bodySchema)));

        Map<String, Object> schema = InputSchemaBuilder.build(null, rb);

        @SuppressWarnings("unchecked")
        Map<String, Object> props = (Map<String, Object>) schema.get("properties");
        assertTrue(props.containsKey("name"));
        assertTrue(props.containsKey("tag"));

        @SuppressWarnings("unchecked")
        List<String> required = (List<String>) schema.get("required");
        assertTrue(required.contains("name"));
    }

    @Test
    void buildWithNonObjectRequestBody() {
        StringSchema bodySchema = new StringSchema();
        RequestBody rb = new RequestBody()
                .required(true)
                .description("Raw payload")
                .content(new Content().addMediaType("application/json",
                        new MediaType().schema(bodySchema)));

        Map<String, Object> schema = InputSchemaBuilder.build(null, rb);

        @SuppressWarnings("unchecked")
        Map<String, Object> props = (Map<String, Object>) schema.get("properties");
        assertTrue(props.containsKey("body"));

        @SuppressWarnings("unchecked")
        Map<String, Object> bodyProp = (Map<String, Object>) props.get("body");
        assertEquals("string", bodyProp.get("type"));
        assertEquals("Raw payload", bodyProp.get("description"));

        @SuppressWarnings("unchecked")
        List<String> required = (List<String>) schema.get("required");
        assertTrue(required.contains("body"));
    }

    @Test
    void buildMergesParamsAndBody() {
        Parameter pathParam = new Parameter()
                .name("petId")
                .in("path")
                .required(true)
                .schema(new io.swagger.v3.oas.models.media.IntegerSchema());

        ObjectSchema bodySchema = new ObjectSchema();
        bodySchema.addProperty("name", new StringSchema());

        RequestBody rb = new RequestBody()
                .content(new Content().addMediaType("application/json",
                        new MediaType().schema(bodySchema)));

        Map<String, Object> schema = InputSchemaBuilder.build(List.of(pathParam), rb);

        @SuppressWarnings("unchecked")
        Map<String, Object> props = (Map<String, Object>) schema.get("properties");
        assertTrue(props.containsKey("petId"));
        assertTrue(props.containsKey("name"));
    }

    @Test
    void paramDescriptionIncludesLocation() {
        Parameter p = new Parameter()
                .name("X-Request-Id")
                .in("header")
                .description("Correlation ID")
                .schema(new StringSchema());

        Map<String, Object> schema = InputSchemaBuilder.build(List.of(p), null);

        @SuppressWarnings("unchecked")
        Map<String, Object> props = (Map<String, Object>) schema.get("properties");

        @SuppressWarnings("unchecked")
        Map<String, Object> paramSchema = (Map<String, Object>) props.get("X-Request-Id");
        String desc = (String) paramSchema.get("description");
        assertTrue(desc.contains("Correlation ID"));
        assertTrue(desc.contains("header parameter"));
    }

    @Test
    void bodyDoesNotOverrideExistingParam() {
        Parameter queryParam = new Parameter()
                .name("name")
                .in("query")
                .required(true)
                .schema(new StringSchema());

        ObjectSchema bodySchema = new ObjectSchema();
        bodySchema.addProperty("name", new StringSchema());

        RequestBody rb = new RequestBody()
                .content(new Content().addMediaType("application/json",
                        new MediaType().schema(bodySchema)));

        Map<String, Object> schema = InputSchemaBuilder.build(List.of(queryParam), rb);

        @SuppressWarnings("unchecked")
        Map<String, Object> props = (Map<String, Object>) schema.get("properties");
        assertEquals(1, props.size());

        @SuppressWarnings("unchecked")
        Map<String, Object> nameSchema = (Map<String, Object>) props.get("name");
        assertTrue(nameSchema.get("description").toString().contains("query parameter"));
    }
}
