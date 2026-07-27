# Nova AI Agent SDK

[![Java Version](https://img.shields.io/badge/Java-25-orange.svg)](https://openjdk.org/projects/jdk/25/)
[![License](https://img.shields.io/badge/License-MIT-blue.svg)](LICENSE)
[![Build Status](https://img.shields.io/badge/Build-Passing-brightgreen.svg)](https://github.com/nova-ai/nova-ai-agent-sdk)

**Nova AI Agent SDK** is a modern, modular, production-ready AI Agent SDK written in **Java 25**. It provides a simple, fluent API for building autonomous AI agents with native Virtual Threads, automated tool execution, multi-LLM provider support, sliding window memory, RAG pipelines, and Spring Boot auto-configuration.

---

## Key Features

- **Java 25 Native**: Uses Virtual Threads, Records, Sealed Interfaces, and Pattern Matching.
- **Fluent Agent API**: Build agents with clean, chainable builder calls.
- **Multi-Provider Support**: Ready-to-use providers for:
  - **OpenAI** (`gpt-4o`, `gpt-4o-mini`)
  - **Google Gemini** (`gemini-1.5-flash`, `gemini-1.5-pro`)
  - **Anthropic Claude** (`claude-3-5-sonnet`)
  - **Ollama** (Local models: `llama3`, `mistral`, `qwen`)
- **Automated Tool Calling**: Define tools once and let Nova agents handle function call resolution loops automatically.
- **Conversation Memory**: `InMemoryMemory`, `SlidingWindowMemory`, `TokenLimitedMemory`.
- **RAG Subsystem**: Document loading, recursive text splitting, in-memory vector store, and cosine-similarity retrieval.
- **Resilience & Rate Limiting**: Built-in exponential backoff retries and Token Bucket rate limiter.
- **Spring Boot Starter**: Auto-configures agent beans with `nova.*` application properties.

---

## Quick Start

### 1. Fluent Agent API

```java
import io.nova.core.agent.Nova;
import io.nova.core.agent.NovaAgent;
import io.nova.memory.InMemoryMemory;
import io.nova.openai.OpenAIProvider;
import io.nova.tools.builtin.CalculatorTool;
import io.nova.tools.builtin.WeatherTool;

public class App {
    public static void main(String[] args) {
        NovaAgent agent = Nova.builder()
                .provider(OpenAIProvider.builder(System.getenv("OPENAI_API_KEY")).build())
                .memory(InMemoryMemory.create())
                .tool(new WeatherTool())
                .tool(new CalculatorTool())
                .systemPrompt("You are a helpful AI travel and assistant agent.")
                .build();

        String response = agent.chat("Plan a weekend trip to Tokyo and calculate 5 * 12");
        System.out.println(response);
    }
}
```

### 2. Streaming Output

```java
agent.stream("Write a short story about space exploration")
     .onToken(System.out::print)
     .onComplete(() -> System.out.println("\n--- Done ---"))
     .start();
```

---

## Module Overview

| Module | Description |
| :--- | :--- |
| `nova-core` | Core domain models, Agent API, retry policies, rate limiters, metrics hooks |
| `nova-http` | Non-blocking HTTP wrapper using Java Virtual Threads & SSE parser |
| `nova-memory` | In-memory, sliding window, and token-limited conversation memory |
| `nova-tools` | Tool execution engine and built-in tools (Calculator, Weather, Time, Random) |
| `nova-rag` | Document loaders, text splitters, vector store, and retrieval pipeline |
| `nova-openai` | OpenAI LLM provider integration |
| `nova-gemini` | Google Gemini LLM provider integration |
| `nova-ollama` | Ollama local LLM provider integration |
| `nova-anthropic` | Anthropic Claude LLM provider integration |
| `nova-spring-boot` | Spring Boot 3.4+ auto-configuration starter |
| `examples` | Executable sample applications |

---

## Spring Boot Integration

Add `nova-spring-boot` dependency and set properties in `application.properties`:

```properties
nova.provider=openai
nova.api-key=your-api-key
nova.model=gpt-4o
nova.system-prompt=You are a customer support agent.
```

Inject `NovaAgent` in your Spring service:

```java
@Service
public class ChatService {
    private final NovaAgent agent;

    public ChatService(NovaAgent agent) {
        this.agent = agent;
    }

    public String ask(String prompt) {
        return agent.chat(prompt);
    }
}
```

---

## Building from Source

Requirements: **Java 25** and **Maven 3.9+**.

```bash
git clone https://github.com/nova-ai/nova-ai-agent-sdk.git
cd nova-ai-agent-sdk
mvn clean verify
```

---

## License

Distributed under the [MIT License](LICENSE).
