package com.openapi.mcp;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.parser.OpenAPIV3Parser;
import io.swagger.v3.parser.core.models.ParseOptions;
import io.swagger.v3.parser.core.models.SwaggerParseResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

final class SpecLoader {

    private static final Logger log = LoggerFactory.getLogger(SpecLoader.class);

    private SpecLoader() {}

    static OpenAPI load(String location) {
        ParseOptions options = new ParseOptions();
        options.setResolve(true);
        options.setResolveFully(true);
        options.setFlatten(true);

        SwaggerParseResult result = new OpenAPIV3Parser().readLocation(location, null, options);

        if (result.getMessages() != null && !result.getMessages().isEmpty()) {
            for (String msg : result.getMessages()) {
                log.warn("OpenAPI parse warning: {}", msg);
            }
        }

        OpenAPI openAPI = result.getOpenAPI();
        if (openAPI == null) {
            String errors = result.getMessages() != null
                    ? String.join("; ", result.getMessages())
                    : "unknown error";
            throw new SpecLoadException("Failed to parse OpenAPI spec: " + errors);
        }

        if (openAPI.getPaths() == null || openAPI.getPaths().isEmpty()) {
            throw new SpecLoadException("OpenAPI spec contains no paths");
        }

        log.info("Loaded OpenAPI spec: {} ({} paths)",
                openAPI.getInfo() != null ? openAPI.getInfo().getTitle() : "untitled",
                openAPI.getPaths().size());

        return openAPI;
    }

    static final class SpecLoadException extends RuntimeException {
        SpecLoadException(String message) {
            super(message);
        }

        SpecLoadException(String message, Throwable cause) {
            super(message, cause);
        }
    }
}
