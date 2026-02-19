package com.openapi.mcp;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.modelcontextprotocol.json.jackson2.JacksonMcpJsonMapper;
import io.modelcontextprotocol.server.McpServer;
import io.modelcontextprotocol.server.McpServerFeatures.SyncToolSpecification;
import io.modelcontextprotocol.server.McpSyncServer;
import io.modelcontextprotocol.server.transport.StdioServerTransportProvider;
import io.modelcontextprotocol.spec.McpSchema.ServerCapabilities;
import io.swagger.v3.oas.models.OpenAPI;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;

public class OpenApiMcpServer {

    private static final Logger log = LoggerFactory.getLogger(OpenApiMcpServer.class);
    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    public static void main(String[] args) {
        try {
            ServerConfig config = ServerConfig.fromArgs(args);

            OpenAPI openAPI = SpecLoader.load(config.specLocation());

            String baseUrl = deriveBaseUrl(openAPI, config.specLocation());
            log.info("Using base URL: {}", baseUrl);

            AuthProvider authProvider = AuthProviders.create(config);
            RateLimiter rateLimiter = new RateLimiter(config.maxRequestsPerMinute());
            RequestBuilder requestBuilder = new RequestBuilder(
                    baseUrl, authProvider, config.connectTimeoutSeconds(), config.requestTimeoutSeconds());
            HttpApiClient apiClient = new HttpApiClient(
                    requestBuilder, rateLimiter, config.connectTimeoutSeconds(), config.maxResponseLength());

            OperationFilter filter = new OperationFilter(config);
            ToolGenerator generator = new ToolGenerator(filter, apiClient);
            List<SyncToolSpecification> tools = generator.generate(openAPI);

            if (tools.isEmpty()) {
                log.error("No tools generated from spec. Check filters or spec content.");
                System.exit(1);
            }

            startServer(config, tools);
        } catch (Exception e) {
            log.error("Failed to start OpenAPI MCP server: {}", e.getMessage());
            System.exit(1);
        }
    }

    private static void startServer(ServerConfig config, List<SyncToolSpecification> tools) {
        var transport = new StdioServerTransportProvider(
                new JacksonMcpJsonMapper(OBJECT_MAPPER));

        McpSyncServer server = McpServer.sync(transport)
                .serverInfo(config.serverName(), config.serverVersion())
                .capabilities(ServerCapabilities.builder()
                        .tools(true)
                        .build())
                .tools(tools)
                .build();

        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            log.info("Shutting down OpenAPI MCP server");
            server.close();
        }));

        log.info("OpenAPI MCP server started ({} tools)", tools.size());
    }

    static String deriveBaseUrl(OpenAPI openAPI, String specLocation) {
        if (openAPI.getServers() != null && !openAPI.getServers().isEmpty()) {
            String serverUrl = openAPI.getServers().get(0).getUrl();
            if (serverUrl != null && !serverUrl.isBlank() && !"/".equals(serverUrl)) {
                if (serverUrl.startsWith("http://") || serverUrl.startsWith("https://")) {
                    return serverUrl.replaceAll("/$", "");
                }
                if (serverUrl.startsWith("/") && specLocation.startsWith("http")) {
                    try {
                        var uri = java.net.URI.create(specLocation);
                        return uri.getScheme() + "://" + uri.getHost()
                                + (uri.getPort() > 0 ? ":" + uri.getPort() : "")
                                + serverUrl.replaceAll("/$", "");
                    } catch (Exception ignored) {}
                }
            }
        }
        if (specLocation.startsWith("http")) {
            try {
                var uri = java.net.URI.create(specLocation);
                return uri.getScheme() + "://" + uri.getHost()
                        + (uri.getPort() > 0 ? ":" + uri.getPort() : "");
            } catch (Exception ignored) {}
        }
        return "http://localhost";
    }
}
