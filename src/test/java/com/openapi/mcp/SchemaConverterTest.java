package com.openapi.mcp;

import io.swagger.v3.oas.models.media.*;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class SchemaConverterTest {

    @Test
    void convertNullSchema() {
        Map<String, Object> result = SchemaConverter.convert(null);
        assertEquals("object", result.get("type"));
    }

    @Test
    void convertStringSchema() {
        StringSchema schema = new StringSchema();
        schema.setDescription("A name");
        Map<String, Object> result = SchemaConverter.convert(schema);
        assertEquals("string", result.get("type"));
        assertEquals("A name", result.get("description"));
    }

    @Test
    void convertIntegerSchema() {
        IntegerSchema schema = new IntegerSchema();
        schema.setFormat("int64");
        schema.setMinimum(BigDecimal.ZERO);
        schema.setMaximum(BigDecimal.valueOf(100));
        Map<String, Object> result = SchemaConverter.convert(schema);
        assertEquals("integer", result.get("type"));
        assertEquals("int64", result.get("format"));
        assertEquals(BigDecimal.ZERO, result.get("minimum"));
        assertEquals(BigDecimal.valueOf(100), result.get("maximum"));
    }

    @Test
    void convertNumberSchema() {
        NumberSchema schema = new NumberSchema();
        schema.setFormat("double");
        Map<String, Object> result = SchemaConverter.convert(schema);
        assertEquals("number", result.get("type"));
        assertEquals("double", result.get("format"));
    }

    @Test
    void convertBooleanSchema() {
        BooleanSchema schema = new BooleanSchema();
        Map<String, Object> result = SchemaConverter.convert(schema);
        assertEquals("boolean", result.get("type"));
    }

    @Test
    void convertStringWithEnum() {
        StringSchema schema = new StringSchema();
        schema.setEnum(List.of("red", "green", "blue"));
        Map<String, Object> result = SchemaConverter.convert(schema);
        assertEquals("string", result.get("type"));
        assertEquals(List.of("red", "green", "blue"), result.get("enum"));
    }

    @Test
    void convertStringWithPattern() {
        StringSchema schema = new StringSchema();
        schema.setPattern("^[0-9]+$");
        schema.setMinLength(1);
        schema.setMaxLength(10);
        Map<String, Object> result = SchemaConverter.convert(schema);
        assertEquals("^[0-9]+$", result.get("pattern"));
        assertEquals(1, result.get("minLength"));
        assertEquals(10, result.get("maxLength"));
    }

    @Test
    void convertObjectSchema() {
        ObjectSchema schema = new ObjectSchema();
        schema.addProperty("name", new StringSchema());
        schema.addProperty("age", new IntegerSchema());
        schema.setRequired(List.of("name"));

        Map<String, Object> result = SchemaConverter.convert(schema);
        assertEquals("object", result.get("type"));

        @SuppressWarnings("unchecked")
        Map<String, Object> props = (Map<String, Object>) result.get("properties");
        assertNotNull(props);
        assertTrue(props.containsKey("name"));
        assertTrue(props.containsKey("age"));

        @SuppressWarnings("unchecked")
        List<String> required = (List<String>) result.get("required");
        assertEquals(List.of("name"), required);
    }

    @Test
    void convertArraySchema() {
        ArraySchema schema = new ArraySchema();
        schema.setItems(new StringSchema());
        schema.setMinItems(1);
        schema.setMaxItems(50);

        Map<String, Object> result = SchemaConverter.convert(schema);
        assertEquals("array", result.get("type"));
        assertEquals(1, result.get("minItems"));
        assertEquals(50, result.get("maxItems"));

        @SuppressWarnings("unchecked")
        Map<String, Object> items = (Map<String, Object>) result.get("items");
        assertEquals("string", items.get("type"));
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    @Test
    void convertAllOf() {
        Schema schema = new Schema<>();
        ObjectSchema part1 = new ObjectSchema();
        part1.addProperty("id", new IntegerSchema());
        part1.setRequired(List.of("id"));

        ObjectSchema part2 = new ObjectSchema();
        part2.addProperty("name", new StringSchema());
        part2.setRequired(List.of("name"));

        schema.setAllOf(List.of(part1, part2));

        Map<String, Object> result = SchemaConverter.convert(schema);
        assertEquals("object", result.get("type"));

        Map<String, Object> props = (Map<String, Object>) result.get("properties");
        assertTrue(props.containsKey("id"));
        assertTrue(props.containsKey("name"));

        List<String> required = (List<String>) result.get("required");
        assertTrue(required.contains("id"));
        assertTrue(required.contains("name"));
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    @Test
    void convertOneOf() {
        Schema schema = new Schema<>();
        ObjectSchema opt1 = new ObjectSchema();
        opt1.addProperty("card", new StringSchema());

        ObjectSchema opt2 = new ObjectSchema();
        opt2.addProperty("bank", new StringSchema());

        schema.setOneOf(List.of(opt1, opt2));

        Map<String, Object> result = SchemaConverter.convert(schema);
        assertTrue(result.containsKey("oneOf"));

        List<Map<String, Object>> oneOf = (List<Map<String, Object>>) result.get("oneOf");
        assertEquals(2, oneOf.size());
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    @Test
    void convertAnyOf() {
        Schema schema = new Schema<>();
        schema.setAnyOf(List.of(new StringSchema(), new IntegerSchema()));

        Map<String, Object> result = SchemaConverter.convert(schema);
        assertTrue(result.containsKey("anyOf"));

        List<Map<String, Object>> anyOf = (List<Map<String, Object>>) result.get("anyOf");
        assertEquals(2, anyOf.size());
    }

    @Test
    void convertNestedObject() {
        ObjectSchema address = new ObjectSchema();
        address.addProperty("street", new StringSchema());
        address.addProperty("city", new StringSchema());

        ObjectSchema schema = new ObjectSchema();
        schema.addProperty("name", new StringSchema());
        schema.addProperty("address", address);

        Map<String, Object> result = SchemaConverter.convert(schema);

        @SuppressWarnings("unchecked")
        Map<String, Object> props = (Map<String, Object>) result.get("properties");

        @SuppressWarnings("unchecked")
        Map<String, Object> addrSchema = (Map<String, Object>) props.get("address");
        assertEquals("object", addrSchema.get("type"));

        @SuppressWarnings("unchecked")
        Map<String, Object> addrProps = (Map<String, Object>) addrSchema.get("properties");
        assertTrue(addrProps.containsKey("street"));
        assertTrue(addrProps.containsKey("city"));
    }

    @Test
    void convertSchemaWithDefault() {
        IntegerSchema schema = new IntegerSchema();
        schema.setDefault(25);
        Map<String, Object> result = SchemaConverter.convert(schema);
        assertEquals(25, result.get("default"));
    }
}
