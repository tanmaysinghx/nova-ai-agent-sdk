package io.nova.core.resilience;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class RetryPolicyTest {

    @Test
    @DisplayName("Should succeed on first attempt without retrying")
    void testSuccessFirstTry() {
        RetryPolicy policy = RetryPolicy.fixed(3, Duration.ofMillis(10));
        String result = policy.execute(() -> "success");
        assertEquals("success", result);
    }

    @Test
    @DisplayName("Should retry failed operation up to maxAttempts")
    void testRetryFailureThenSuccess() {
        RetryPolicy policy = RetryPolicy.fixed(3, Duration.ofMillis(10));
        AtomicInteger count = new AtomicInteger(0);

        String result = policy.execute(() -> {
            if (count.incrementAndGet() < 2) {
                throw new RuntimeException("Temporary failure");
            }
            return "recovered";
        });

        assertEquals(2, count.get());
        assertEquals("recovered", result);
    }

    @Test
    @DisplayName("Should throw exception after exhausting all attempts")
    void testExhaustAttempts() {
        RetryPolicy policy = RetryPolicy.fixed(3, Duration.ofMillis(10));
        AtomicInteger count = new AtomicInteger(0);

        assertThrows(RuntimeException.class, () -> policy.execute(() -> {
            count.incrementAndGet();
            throw new RuntimeException("Persistent failure");
        }));

        assertEquals(3, count.get());
    }
}
