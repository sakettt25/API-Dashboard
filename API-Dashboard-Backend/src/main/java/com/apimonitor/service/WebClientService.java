package com.apimonitor.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.time.Duration;

/**
 * Service responsible for making HTTP calls to monitored APIs.
 * Uses WebClient for fully non-blocking HTTP requests.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class WebClientService {

    private final WebClient webClient;

    /**
     * Call an external API and return the result.
     *
     * @param url             Target URL
     * @param method          HTTP method (GET, POST, etc.)
     * @param timeoutSeconds  Request timeout in seconds
     * @return CheckResult containing status code, response time, and success/error info
     */
    public Mono<CheckResult> callApi(String url, String method, int timeoutSeconds) {
        long startTime = System.currentTimeMillis();
        HttpMethod httpMethod = HttpMethod.valueOf(method.toUpperCase());

        return webClient.method(httpMethod)
                .uri(url)
                .retrieve()
                .toBodilessEntity()
                .timeout(Duration.ofSeconds(timeoutSeconds))
                .map(response -> {
                    long responseTime = System.currentTimeMillis() - startTime;
                    int statusCode = response.getStatusCode().value();
                    return new CheckResult(statusCode, responseTime, true, null);
                })
                .onErrorResume(ex -> {
                    long responseTime = System.currentTimeMillis() - startTime;
                    String errorMsg = ex.getMessage() != null
                            ? ex.getMessage().substring(0, Math.min(ex.getMessage().length(), 500))
                            : "Unknown error";
                    log.warn("API check failed for {}: {}", url, errorMsg);
                    return Mono.just(new CheckResult(0, responseTime, false, errorMsg));
                });
    }

    /**
     * Result of an API health check.
     */
    public record CheckResult(
            int statusCode,
            long responseTimeMs,
            boolean success,
            String errorMessage
    ) {}
}
