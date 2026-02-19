package com.openapi.mcp;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class HttpApiClientTest {

    @Test
    void maxResponseLengthExposed() {
        RequestBuilder rb = new RequestBuilder(
                "https://example.com", AuthProviders.none(), 10, 30);
        HttpApiClient client = new HttpApiClient(rb, new RateLimiter(100), 10, 25_000);
        assertEquals(25_000, client.maxResponseLength());
    }

    @Test
    void rateLimiterEnforced() {
        RequestBuilder rb = new RequestBuilder(
                "https://example.com", AuthProviders.none(), 10, 30);
        RateLimiter limiter = new RateLimiter(1);
        HttpApiClient client = new HttpApiClient(rb, limiter, 10, 50_000);

        io.swagger.v3.oas.models.Operation op = new io.swagger.v3.oas.models.Operation();

        // First call should fail because the target isn't real, but rate limiter passes
        assertThrows(HttpApiClient.ApiException.class,
                () -> client.execute("/test", "GET", op, null));

        // Second call should be rate limited
        assertThrows(RateLimiter.RateLimitExceededException.class,
                () -> client.execute("/test", "GET", op, null));
    }
}
