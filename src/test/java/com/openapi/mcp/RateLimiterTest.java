package com.openapi.mcp;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class RateLimiterTest {

    @Test
    void allowsRequestsUnderLimit() {
        RateLimiter limiter = new RateLimiter(10);
        for (int i = 0; i < 10; i++) {
            assertDoesNotThrow(limiter::checkAndRecord);
        }
    }

    @Test
    void throwsWhenLimitExceeded() {
        RateLimiter limiter = new RateLimiter(5);
        for (int i = 0; i < 5; i++) {
            limiter.checkAndRecord();
        }
        assertThrows(RateLimiter.RateLimitExceededException.class, limiter::checkAndRecord);
    }

    @Test
    void countsRequestsCorrectly() {
        RateLimiter limiter = new RateLimiter(100);
        assertEquals(0, limiter.getRequestCountLastMinute());
        limiter.checkAndRecord();
        limiter.checkAndRecord();
        limiter.checkAndRecord();
        assertEquals(3, limiter.getRequestCountLastMinute());
    }

    @Test
    void defaultConstructorSetsReasonableLimit() {
        RateLimiter limiter = new RateLimiter();
        for (int i = 0; i < 60; i++) {
            assertDoesNotThrow(limiter::checkAndRecord);
        }
        assertThrows(RateLimiter.RateLimitExceededException.class, limiter::checkAndRecord);
    }

    @Test
    void exceptionMessageContainsDetails() {
        RateLimiter limiter = new RateLimiter(1);
        limiter.checkAndRecord();
        try {
            limiter.checkAndRecord();
            fail("Expected exception");
        } catch (RateLimiter.RateLimitExceededException e) {
            assertTrue(e.getMessage().contains("Rate limit exceeded"));
            assertTrue(e.getMessage().contains("max 1"));
        }
    }
}
