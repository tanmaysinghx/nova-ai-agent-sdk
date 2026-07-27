package io.nova.http;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class NovaHttpClientTest {

    @Test
    @DisplayName("Should create instance with default configuration")
    void testCreateInstance() {
        NovaHttpClient client = NovaHttpClient.create();
        assertNotNull(client);
    }

    @Test
    @DisplayName("Should throw exception for null URL input")
    void testNullUrlValidation() {
        NovaHttpClient client = NovaHttpClient.create(Duration.ofSeconds(5));
        assertThrows(NullPointerException.class, () -> client.post(null, Map.of(), "{}"));
        assertThrows(NullPointerException.class, () -> client.postStream(null, Map.of(), "{}"));
    }

    @Test
    @DisplayName("HttpResponseException properties test")
    void testHttpResponseException() {
        HttpResponseException ex = new HttpResponseException(404, "Not Found", Map.of("X-Header", "Val"));
        assertEquals(404, ex.getStatusCode());
        assertEquals("Not Found", ex.getBody());
        assertEquals("Val", ex.getHeaders().get("X-Header"));
    }
}
