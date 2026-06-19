package com.apimonitor.config;

import com.apimonitor.websocket.NotificationWebSocketHandler;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.reactive.HandlerMapping;
import org.springframework.web.reactive.handler.SimpleUrlHandlerMapping;
import org.springframework.web.reactive.socket.server.support.WebSocketHandlerAdapter;

import java.util.Map;

/**
 * WebSocket configuration for Spring WebFlux.
 * Maps the WebSocket endpoint and registers the handler adapter.
 */
@Configuration
@RequiredArgsConstructor
public class WebSocketConfig {

    private final NotificationWebSocketHandler notificationWebSocketHandler;

    /**
     * Map the WebSocket endpoint to our handler.
     * Order 1 ensures this mapping takes priority.
     */
    @Bean
    public HandlerMapping webSocketHandlerMapping() {
        return new SimpleUrlHandlerMapping(
                Map.of("/ws/notifications", notificationWebSocketHandler),
                1  // High priority order
        );
    }

    /**
     * Required adapter for WebSocket handling in WebFlux.
     */
    @Bean
    public WebSocketHandlerAdapter webSocketHandlerAdapter() {
        return new WebSocketHandlerAdapter();
    }
}
