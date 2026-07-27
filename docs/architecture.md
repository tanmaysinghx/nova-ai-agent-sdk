# Nova AI Agent SDK - Architecture Documentation

## Overview

**Nova AI Agent SDK** is a modular, high-performance Java 25 library built for creating intelligent AI agents. It leverages Virtual Threads, strong domain typing with Records and Sealed Interfaces, and zero external HTTP overhead using native Java `HttpClient`.

```mermaid
graph TD
    Client[Developer Application] -->|Nova.builder| Core[nova-core]
    Core --> Agent[NovaAgent Engine]
    
    subgraph Core Abstractions
        Agent --> ProviderSpec[LlmProvider Interface]
        Agent --> MemSpec[Memory Interface]
        Agent --> ToolSpec[Tool Interface]
        Agent --> Resil[RetryPolicy & RateLimiter]
    end

    subgraph Memory Implementations
        MemSpec --> InMem[InMemoryMemory]
        MemSpec --> Sliding[SlidingWindowMemory]
        MemSpec --> Token[TokenLimitedMemory]
    end

    subgraph Tool Registry & Built-ins
        ToolSpec --> Calc[CalculatorTool]
        ToolSpec --> Weather[WeatherTool]
        ToolSpec --> Time[TimeTool]
        ToolSpec --> Rand[RandomNumberTool]
    end

    subgraph HTTP & Stream Engine
        HTTPClient[nova-http / Virtual Threads] --> SSE[SseParser]
    end

    subgraph Providers
        ProviderSpec --> OpenAI[nova-openai]
        ProviderSpec --> Gemini[nova-gemini]
        ProviderSpec --> Ollama[nova-ollama]
        ProviderSpec --> Anthropic[nova-anthropic]
    end

    OpenAI --> HTTPClient
    Gemini --> HTTPClient
    Ollama --> HTTPClient
    Anthropic --> HTTPClient

    subgraph Spring Integration
        SpringBoot[nova-spring-boot] -->|Auto-Configuration| Core
    end
```

## Modular Design

1. **`nova-core`**: Core domain model (`ChatMessage`, `ChatRequest`, `ChatResponse`), fluent `Nova` builder, automated tool execution loop, retry strategy, token-bucket rate limiter, and metrics hooks.
2. **`nova-http`**: Non-blocking HTTP wrapper configured with Java 25 Virtual Threads (`Executors.newVirtualThreadPerTaskExecutor()`) and SSE stream parser.
3. **`nova-memory`**: Thread-safe memory strategies (`InMemoryMemory`, `SlidingWindowMemory`, `TokenLimitedMemory`).
4. **`nova-tools`**: Tool execution engine and built-in tools (`CalculatorTool`, `WeatherTool`, `TimeTool`, `RandomNumberTool`).
5. **`nova-rag`**: End-to-end document loading, text splitting (`RecursiveCharacterTextSplitter`), hashing vector store (`InMemoryVectorStore`), and RAG retriever.
6. **`nova-openai`**: OpenAI LLM Provider (`gpt-4o`, `gpt-4o-mini`).
7. **`nova-gemini`**: Google Gemini LLM Provider (`gemini-1.5-flash`, `gemini-1.5-pro`).
8. **`nova-ollama`**: Ollama LLM Provider for local models (`llama3`, `mistral`, `qwen`).
9. **`nova-anthropic`**: Anthropic Claude LLM Provider (`claude-3-5-sonnet`).
10. **`nova-spring-boot`**: Spring Boot Starter providing auto-configuration and `nova.*` property bindings.

## Dynamic Tool Calling Flow

```mermaid
sequenceDiagram
    participant User
    participant Agent as NovaAgent
    participant Provider as LlmProvider
    participant Tool as Tool Implementation

    User->>Agent: chat("What is 15 + 27?")
    Agent->>Provider: chat(request with tools)
    Provider-->>Agent: ChatResponse (ToolCall: calculator add 15,27)
    Agent->>Tool: execute(operation: add, a:15, b:27)
    Tool-->>Agent: ToolResult("42.0")
    Agent->>Provider: chat(request with ToolResponseMessage)
    Provider-->>Agent: ChatResponse("The answer is 42.0")
    Agent-->>User: "The answer is 42.0"
```
