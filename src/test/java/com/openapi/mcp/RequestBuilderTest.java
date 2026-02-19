package com.openapi.mcp;

import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.ObjectSchema;
import io.swagger.v3.oas.models.media.StringSchema;
import io.swagger.v3.oas.models.parameters.Parameter;
import io.swagger.v3.oas.models.parameters.RequestBody;
import org.junit.jupiter.api.Test;

import java.net.http.HttpRequest;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class RequestBuilderTest {

    private final RequestBuilder builder = new RequestBuilder(
            "https://api.example.com", AuthProviders.none(), 10, 30);

    @Test
    void buildGetRequest() {
        Operation op = new Operation();
        op.setParameters(List.of(
                new Parameter().name("limit").in("query").schema(new io.swagger.v3.oas.models.media.IntegerSchema())
        ));

        HttpRequest request = builder.build("/pets", "GET", op, Map.of("limit", 10));
        assertEquals("https://api.example.com/pets?limit=10", request.uri().toString());
        assertEquals("GET", request.method());
    }

    @Test
    void buildGetWithPathParam() {
        Operation op = new Operation();
        op.setParameters(List.of(
                new Parameter().name("petId").in("path").schema(new io.swagger.v3.oas.models.media.IntegerSchema())
        ));

        HttpRequest request = builder.build("/pets/{petId}", "GET", op, Map.of("petId", 42));
        assertEquals("https://api.example.com/pets/42", request.uri().toString());
    }

    @Test
    void buildPostWithJsonBody() {
        ObjectSchema bodySchema = new ObjectSchema();
        bodySchema.addProperty("name", new StringSchema());
        bodySchema.addProperty("tag", new StringSchema());

        Operation op = new Operation();
        op.setRequestBody(new RequestBody().content(
                new Content().addMediaType("application/json",
                        new MediaType().schema(bodySchema))));

        HttpRequest request = builder.build("/pets", "POST", op,
                Map.of("name", "Fido", "tag", "dog"));
        assertEquals("POST", request.method());
        assertEquals("https://api.example.com/pets", request.uri().toString());
        assertTrue(request.headers().firstValue("Content-Type").orElse("").contains("application/json"));
    }

    @Test
    void buildDeleteRequest() {
        Operation op = new Operation();
        op.setParameters(List.of(
                new Parameter().name("petId").in("path").schema(new io.swagger.v3.oas.models.media.IntegerSchema())
        ));

        HttpRequest request = builder.build("/pets/{petId}", "DELETE", op, Map.of("petId", 1));
        assertEquals("DELETE", request.method());
        assertEquals("https://api.example.com/pets/1", request.uri().toString());
    }

    @Test
    void buildPutRequest() {
        ObjectSchema bodySchema = new ObjectSchema();
        bodySchema.addProperty("name", new StringSchema());

        Operation op = new Operation();
        op.setParameters(List.of(
                new Parameter().name("petId").in("path").schema(new io.swagger.v3.oas.models.media.IntegerSchema())
        ));
        op.setRequestBody(new RequestBody().content(
                new Content().addMediaType("application/json",
                        new MediaType().schema(bodySchema))));

        HttpRequest request = builder.build("/pets/{petId}", "PUT", op,
                Map.of("petId", 5, "name", "Rex"));
        assertEquals("PUT", request.method());
        assertTrue(request.uri().toString().contains("/pets/5"));
    }

    @Test
    void buildWithBearerAuth() {
        RequestBuilder authBuilder = new RequestBuilder(
                "https://api.example.com", AuthProviders.bearer("tok123"), 10, 30);

        Operation op = new Operation();
        HttpRequest request = authBuilder.build("/me", "GET", op, Map.of());
        assertEquals("Bearer tok123", request.headers().firstValue("Authorization").orElse(null));
    }

    @Test
    void buildWithQueryApiKey() {
        RequestBuilder authBuilder = new RequestBuilder(
                "https://api.example.com",
                AuthProviders.apiKeyQuery("api_key", "secret"),
                10, 30);

        Operation op = new Operation();
        HttpRequest request = authBuilder.build("/data", "GET", op, Map.of());
        assertTrue(request.uri().toString().contains("api_key=secret"));
    }

    @Test
    void buildWithMixedPathAndQueryParams() {
        Operation op = new Operation();
        op.setParameters(List.of(
                new Parameter().name("orgId").in("path").schema(new StringSchema()),
                new Parameter().name("role").in("query").schema(new StringSchema())
        ));

        HttpRequest request = builder.build("/orgs/{orgId}/members", "GET", op,
                Map.of("orgId", "acme", "role", "admin"));
        assertEquals("https://api.example.com/orgs/acme/members?role=admin", request.uri().toString());
    }

    @Test
    void buildWithNoArgs() {
        Operation op = new Operation();
        HttpRequest request = builder.build("/health", "GET", op, null);
        assertEquals("https://api.example.com/health", request.uri().toString());
    }

    @Test
    void buildUrlEncodesPathParams() {
        Operation op = new Operation();
        op.setParameters(List.of(
                new Parameter().name("name").in("path").schema(new StringSchema())
        ));

        HttpRequest request = builder.build("/users/{name}", "GET", op,
                Map.of("name", "hello world"));
        assertTrue(request.uri().toString().contains("hello+world")
                || request.uri().toString().contains("hello%20world"));
    }

    @Test
    void trailingSlashOnBaseUrlNormalized() {
        RequestBuilder slashBuilder = new RequestBuilder(
                "https://api.example.com/", AuthProviders.none(), 10, 30);
        Operation op = new Operation();
        HttpRequest request = slashBuilder.build("/pets", "GET", op, Map.of());
        assertEquals("https://api.example.com/pets", request.uri().toString());
    }
}
