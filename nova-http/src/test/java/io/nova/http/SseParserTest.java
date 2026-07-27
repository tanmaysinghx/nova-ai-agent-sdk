package io.nova.http;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class SseParserTest {

    @Test
    @DisplayName("Should parse standard SSE stream with data and done tokens")
    void testParseStandardSse() {
        String rawSse = """
                event: message
                data: {"content": "Hello"}
                
                event: message
                data: {"content": " world"}
                
                data: [DONE]
                """;

        SseParser parser = new SseParser();
        ByteArrayInputStream is = new ByteArrayInputStream(rawSse.getBytes(StandardCharsets.UTF_8));

        List<SseEvent> events = parser.parse(is).toList();

        assertEquals(3, events.size());
        assertEquals("{\"content\": \"Hello\"}", events.get(0).data());
        assertEquals("{\"content\": \" world\"}", events.get(1).data());
        assertEquals("[DONE]", events.get(2).data());
        assertTrue(events.get(2).isDone());
    }

    @Test
    @DisplayName("Should ignore SSE comment lines")
    void testIgnoreComments() {
        String rawSse = """
                : this is a comment
                data: test payload
                
                """;

        SseParser parser = new SseParser();
        ByteArrayInputStream is = new ByteArrayInputStream(rawSse.getBytes(StandardCharsets.UTF_8));

        List<SseEvent> events = parser.parse(is).toList();
        assertEquals(1, events.size());
        assertEquals("test payload", events.get(0).data());
    }
}
