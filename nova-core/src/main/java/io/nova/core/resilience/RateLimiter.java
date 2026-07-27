package io.nova.core.resilience;

import io.nova.core.exception.RateLimitException;

import java.time.Duration;

/**
 * Thread-safe Token Bucket Rate Limiter.
 */
public class RateLimiter {

    private final int capacity;
    private final double tokensPerSecond;
    private double tokens;
    private long lastRefillTime;

    public RateLimiter(int capacity, double tokensPerSecond) {
        if (capacity <= 0 || tokensPerSecond <= 0) {
            throw new IllegalArgumentException("Capacity and tokensPerSecond must be positive");
        }
        this.capacity = capacity;
        this.tokensPerSecond = tokensPerSecond;
        this.tokens = capacity;
        this.lastRefillTime = System.nanoTime();
    }

    public static RateLimiter of(int requestsPerMinute) {
        double tps = requestsPerMinute / 60.0;
        return new RateLimiter(requestsPerMinute, tps);
    }

    public synchronized boolean tryAcquire() {
        refill();
        if (tokens >= 1.0) {
            tokens -= 1.0;
            return true;
        }
        return false;
    }

    public synchronized void acquire() {
        while (!tryAcquire()) {
            double missingTokens = 1.0 - tokens;
            long waitNanos = (long) ((missingTokens / tokensPerSecond) * 1_000_000_000L);
            try {
                long waitMillis = Math.max(1, waitNanos / 1_000_000L);
                Thread.sleep(waitMillis);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new RateLimitException("Rate limiter wait interrupted", e);
            }
        }
    }

    private void refill() {
        long now = System.nanoTime();
        double elapsedSeconds = (now - lastRefillTime) / 1_000_000_000.0;
        if (elapsedSeconds > 0) {
            tokens = Math.min(capacity, tokens + elapsedSeconds * tokensPerSecond);
            lastRefillTime = now;
        }
    }
}
