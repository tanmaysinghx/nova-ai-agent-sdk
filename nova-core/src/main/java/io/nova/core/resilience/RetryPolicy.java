package io.nova.core.resilience;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Duration;
import java.util.Objects;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Supplier;

/**
 * Configurable Retry Policy supporting Fixed Delay and Exponential Backoff.
 */
public record RetryPolicy(
        int maxAttempts,
        Duration initialDelay,
        Duration maxDelay,
        double backoffMultiplier,
        boolean useJitter
) {
    private static final Logger log = LoggerFactory.getLogger(RetryPolicy.class);

    public RetryPolicy {
        if (maxAttempts < 1) {
            throw new IllegalArgumentException("maxAttempts must be at least 1");
        }
        if (initialDelay == null) {
            initialDelay = Duration.ofMillis(500);
        }
        if (maxDelay == null) {
            maxDelay = Duration.ofSeconds(10);
        }
        if (backoffMultiplier < 1.0) {
            backoffMultiplier = 1.5;
        }
    }

    public static RetryPolicy noRetry() {
        return new RetryPolicy(1, Duration.ZERO, Duration.ZERO, 1.0, false);
    }

    public static RetryPolicy fixed(int maxAttempts, Duration delay) {
        return new RetryPolicy(maxAttempts, delay, delay, 1.0, false);
    }

    public static RetryPolicy exponentialBackoff(int maxAttempts, Duration initialDelay, Duration maxDelay) {
        return new RetryPolicy(maxAttempts, initialDelay, maxDelay, 2.0, true);
    }

    public <T> T execute(Supplier<T> action) {
        Objects.requireNonNull(action, "action must not be null");

        int attempt = 0;
        long currentDelayMs = initialDelay.toMillis();

        while (true) {
            attempt++;
            try {
                return action.get();
            } catch (Exception e) {
                if (attempt >= maxAttempts) {
                    log.error("Operation failed after {} attempts", attempt, e);
                    throw e;
                }

                long sleepTimeMs = currentDelayMs;
                if (useJitter) {
                    sleepTimeMs = (long) (currentDelayMs * (0.8 + ThreadLocalRandom.current().nextDouble() * 0.4));
                }

                log.warn("Attempt {} failed. Retrying in {} ms. Error: {}", attempt, sleepTimeMs, e.getMessage());

                try {
                    Thread.sleep(sleepTimeMs);
                } catch (InterruptedException ie) {
                    Thread.currentThread().interrupt();
                    throw new RuntimeException("Retry interrupted", ie);
                }

                currentDelayMs = Math.min((long) (currentDelayMs * backoffMultiplier), maxDelay.toMillis());
            }
        }
    }
}
