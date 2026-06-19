package com.apimonitor.exception;

import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.bind.support.WebExchangeBindException;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.util.stream.Collectors;

/**
 * Global exception handler for the entire application.
 * Catches exceptions thrown by controllers and services,
 * and returns consistent ErrorResponse DTOs.
 */
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    /**
     * Handle API not found (404).
     */
    @ExceptionHandler(ApiNotFoundException.class)
    public Mono<ResponseEntity<ErrorResponse>> handleApiNotFound(ApiNotFoundException ex,
                                                                  ServerWebExchange exchange) {
        log.warn("API not found: {}", ex.getMessage());
        return buildResponse(HttpStatus.NOT_FOUND, ex.getMessage(), exchange);
    }

    /**
     * Handle duplicate user registration (409).
     */
    @ExceptionHandler(UserAlreadyExistsException.class)
    public Mono<ResponseEntity<ErrorResponse>> handleUserAlreadyExists(UserAlreadyExistsException ex,
                                                                        ServerWebExchange exchange) {
        log.warn("User already exists: {}", ex.getMessage());
        return buildResponse(HttpStatus.CONFLICT, ex.getMessage(), exchange);
    }

    /**
     * Handle validation errors from @Valid annotations (400).
     */
    @ExceptionHandler(WebExchangeBindException.class)
    public Mono<ResponseEntity<ErrorResponse>> handleValidationError(WebExchangeBindException ex,
                                                                      ServerWebExchange exchange) {
        String message = ex.getFieldErrors().stream()
                .map(error -> error.getField() + ": " + error.getDefaultMessage())
                .collect(Collectors.joining(", "));

        log.warn("Validation error: {}", message);
        return buildResponse(HttpStatus.BAD_REQUEST, message, exchange);
    }

    /**
     * Handle invalid credentials (401).
     */
    @ExceptionHandler(RuntimeException.class)
    public Mono<ResponseEntity<ErrorResponse>> handleRuntimeException(RuntimeException ex,
                                                                       ServerWebExchange exchange) {
        String message = ex.getMessage();
        HttpStatus status = HttpStatus.INTERNAL_SERVER_ERROR;

        if (message != null && message.contains("Invalid email or password")) {
            status = HttpStatus.UNAUTHORIZED;
        }

        log.error("Runtime exception: {}", message, ex);
        return buildResponse(status, message, exchange);
    }

    /**
     * Catch-all for any unhandled exceptions (500).
     */
    @ExceptionHandler(Exception.class)
    public Mono<ResponseEntity<ErrorResponse>> handleGenericException(Exception ex,
                                                                       ServerWebExchange exchange) {
        log.error("Unhandled exception: {}", ex.getMessage(), ex);
        return buildResponse(HttpStatus.INTERNAL_SERVER_ERROR,
                "An unexpected error occurred", exchange);
    }

    /**
     * Build a consistent error response.
     */
    private Mono<ResponseEntity<ErrorResponse>> buildResponse(HttpStatus status,
                                                                String message,
                                                                ServerWebExchange exchange) {
        String path = exchange.getRequest().getPath().value();

        ErrorResponse error = ErrorResponse.builder()
                .status(status.value())
                .error(status.getReasonPhrase())
                .message(message)
                .path(path)
                .build();

        return Mono.just(ResponseEntity.status(status).body(error));
    }
}
