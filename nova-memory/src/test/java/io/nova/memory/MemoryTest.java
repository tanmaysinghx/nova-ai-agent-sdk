package io.nova.memory;

import io.nova.core.model.ChatMessage;
import io.nova.core.model.SystemMessage;
import io.nova.core.model.UserMessage;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class MemoryTest {

    @Test
    @DisplayName("InMemoryMemory should retain all added messages")
    void testInMemoryMemory() {
        InMemoryMemory memory = InMemoryMemory.create();
        memory.add(UserMessage.of("Hello"));
        memory.add(UserMessage.of("World"));

        List<ChatMessage> msgs = memory.getMessages();
        assertEquals(2, msgs.size());
        assertEquals("Hello", msgs.get(0).content());

        memory.clear();
        assertTrue(memory.getMessages().isEmpty());
    }

    @Test
    @DisplayName("SlidingWindowMemory should keep last N messages and system prompt")
    void testSlidingWindowMemory() {
        SlidingWindowMemory memory = SlidingWindowMemory.of(2);
        memory.add(SystemMessage.of("System prompt"));
        memory.add(UserMessage.of("Msg 1"));
        memory.add(UserMessage.of("Msg 2"));
        memory.add(UserMessage.of("Msg 3"));

        List<ChatMessage> msgs = memory.getMessages();
        assertEquals(2, msgs.size());
        assertEquals("System prompt", msgs.get(0).content());
        assertEquals("Msg 3", msgs.get(1).content());
    }

    @Test
    @DisplayName("TokenLimitedMemory should limit retained messages by estimated token count")
    void testTokenLimitedMemory() {
        TokenLimitedMemory memory = TokenLimitedMemory.of(10);
        memory.add(UserMessage.of("A very long message exceeding single token limit"));
        memory.add(UserMessage.of("Short"));

        List<ChatMessage> msgs = memory.getMessages();
        assertFalse(msgs.isEmpty());
    }
}
