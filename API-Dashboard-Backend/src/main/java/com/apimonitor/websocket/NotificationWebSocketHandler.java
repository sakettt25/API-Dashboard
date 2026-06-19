package com.apimonitor.websocket;

import com.apimonitor.dto.NotificationResponse;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.socket.WebSocketHandler;
import org.springframework.web.reactive.socket.WebSocketSession;
import reactor.core.publisher.Mono;
import reactor.core.publisher.Sinks;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * WebSocket handler for real-time notification delivery.
 *
 * Architecture:
 * - Each connected user gets a Sinks.Many (multicast sink) mapped by userId.
 * - When a notification is created, we look up the user's sink and emit the message.
 * - The WebSocket session subscribes to the sink's Flux and streams messages to the client.
 *
 * Client connects to: ws://localhost:8080/ws/notifications?userId={userId}
 */
@Slf4j
@Component
public class NotificationWebSocketHandler implements WebSocketHandler {

    private final Map<Long, Sinks.Many<String>> userSinks = new ConcurrentHashMap<>();
    private final ObjectMapper objectMapper;

    public NotificationWebSocketHandler() {
        this.objectMapper = new ObjectMapper();
        this.objectMapper.registerModule(new JavaTimeModule());
    }

    @Override
    public Mono<Void> handle(WebSocketSession session) {
        String userIdParam = session.getHandshakeInfo().getUri().getQuery();
        Long userId = parseUserId(userIdParam);

        if (userId == null) {
            log.warn("WebSocket connection rejected — missing userId parameter");
            return session.close();
        }

        log.info("WebSocket connected: userId={}, sessionId={}", userId, session.getId());

        Sinks.Many<String> sink = userSinks.computeIfAbsent(userId,
                k -> Sinks.many().multicast().onBackpressureBuffer(256));

        Mono<Void> output = session.send(
                sink.asFlux().map(session::textMessage)
        );

        Mono<Void> input = session.receive()
                .doOnNext(msg -> log.debug("Received from userId={}: {}", userId, msg.getPayloadAsText()))
                .doFinally(signal -> {
                    log.info("WebSocket disconnected: userId={}, signal={}", userId, signal);
                    userSinks.remove(userId);
                })
                .then();

        return Mono.zip(input, output).then();
    }

    /**
     * Send a notification to a connected user via their WebSocket session.
     */
    public void sendToUser(Long userId, NotificationResponse notification) {
        Sinks.Many<String> sink = userSinks.get(userId);
        if (sink != null) {
            try {
                String json = objectMapper.writeValueAsString(notification);
                Sinks.EmitResult result = sink.tryEmitNext(json);
                if (result.isFailure()) {
                    log.warn("Failed to emit WebSocket message for userId={}: {}", userId, result);
                }
            } catch (JsonProcessingException e) {
                log.error("Failed to serialize notification for WebSocket: {}", e.getMessage());
            }
        } else {
            log.debug("User {} is not connected via WebSocket — notification stored in DB only", userId);
        }
    }

    private Long parseUserId(String query) {
        if (query == null || !query.startsWith("userId=")) {
            return null;
        }
        try {
            return Long.parseLong(query.substring("userId=".length()));
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
