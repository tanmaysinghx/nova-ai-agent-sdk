package io.nova.http;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.Executors;
import java.util.stream.Stream;

/**
 * Modern Java HTTP Client wrapper using Virtual Threads.
 */
public class NovaHttpClient {

    private static final Logger log = LoggerFactory.getLogger(NovaHttpClient.class);

    private final HttpClient httpClient;
    private final Duration defaultTimeout;
    private final Map<String, String> defaultHeaders;

    public NovaHttpClient(Duration defaultTimeout, Map<String, String> defaultHeaders) {
        this.defaultTimeout = defaultTimeout != null ? defaultTimeout : Duration.ofSeconds(60);
        this.defaultHeaders = defaultHeaders != null ? Map.copyOf(defaultHeaders) : Map.of();
        this.httpClient = HttpClient.newBuilder()
                .executor(Executors.newVirtualThreadPerTaskExecutor())
                .connectTimeout(this.defaultTimeout)
                .build();
    }

    public static NovaHttpClient create() {
        return new NovaHttpClient(Duration.ofSeconds(60), Map.of());
    }

    public static NovaHttpClient create(Duration timeout) {
        return new NovaHttpClient(timeout, Map.of());
    }

    public String post(String url, Map<String, String> headers, String jsonBody) {
        return post(url, headers, jsonBody, defaultTimeout);
    }

    public String post(String url, Map<String, String> headers, String jsonBody, Duration timeout) {
        Objects.requireNonNull(url, "URL must not be null");
        Objects.requireNonNull(jsonBody, "jsonBody must not be null");

        try {
            HttpRequest.Builder builder = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .timeout(timeout != null ? timeout : defaultTimeout)
                    .header("Content-Type", "application/json");

            defaultHeaders.forEach(builder::header);
            if (headers != null) {
                headers.forEach(builder::header);
            }

            HttpRequest request = builder.POST(HttpRequest.BodyPublishers.ofString(jsonBody)).build();

            log.debug("Sending POST request to {}", url);
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());

            if (response.statusCode() >= 200 && response.statusCode() < 300) {
                return response.body();
            }

            Map<String, String> respHeaders = extractHeaders(response);
            throw new HttpResponseException(response.statusCode(), response.body(), respHeaders);
        } catch (HttpResponseException e) {
            throw e;
        } catch (Exception e) {
            log.error("HTTP POST request to {} failed", url, e);
            throw new RuntimeException("HTTP request execution error", e);
        }
    }

    public Stream<SseEvent> postStream(String url, Map<String, String> headers, String jsonBody) {
        Objects.requireNonNull(url, "URL must not be null");
        Objects.requireNonNull(jsonBody, "jsonBody must not be null");

        try {
            HttpRequest.Builder builder = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .timeout(defaultTimeout)
                    .header("Content-Type", "application/json")
                    .header("Accept", "text/event-stream");

            defaultHeaders.forEach(builder::header);
            if (headers != null) {
                headers.forEach(builder::header);
            }

            HttpRequest request = builder.POST(HttpRequest.BodyPublishers.ofString(jsonBody)).build();

            log.debug("Sending POST stream request to {}", url);
            HttpResponse<InputStream> response = httpClient.send(request, HttpResponse.BodyHandlers.ofInputStream());

            if (response.statusCode() >= 200 && response.statusCode() < 300) {
                return new SseParser().parse(response.body());
            }

            String bodyStr = new String(response.body().readAllBytes());
            Map<String, String> respHeaders = extractHeaders(response);
            throw new HttpResponseException(response.statusCode(), bodyStr, respHeaders);
        } catch (HttpResponseException e) {
            throw e;
        } catch (Exception e) {
            log.error("HTTP stream POST request to {} failed", url, e);
            throw new RuntimeException("HTTP stream execution error", e);
        }
    }

    public String get(String url, Map<String, String> headers) {
        try {
            HttpRequest.Builder builder = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .timeout(defaultTimeout)
                    .GET();

            defaultHeaders.forEach(builder::header);
            if (headers != null) {
                headers.forEach(builder::header);
            }

            HttpRequest request = builder.build();
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());

            if (response.statusCode() >= 200 && response.statusCode() < 300) {
                return response.body();
            }

            Map<String, String> respHeaders = extractHeaders(response);
            throw new HttpResponseException(response.statusCode(), response.body(), respHeaders);
        } catch (HttpResponseException e) {
            throw e;
        } catch (Exception e) {
            log.error("HTTP GET request to {} failed", url, e);
            throw new RuntimeException("HTTP request execution error", e);
        }
    }

    private Map<String, String> extractHeaders(HttpResponse<?> response) {
        Map<String, String> headers = new HashMap<>();
        response.headers().map().forEach((k, v) -> {
            if (!v.isEmpty()) {
                headers.put(k, v.getFirst());
            }
        });
        return headers;
    }
}
