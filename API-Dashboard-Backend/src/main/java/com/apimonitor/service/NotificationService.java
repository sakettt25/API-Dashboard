package com.apimonitor.service;

import com.apimonitor.dto.NotificationResponse;
import com.apimonitor.entity.Notification;
import com.apimonitor.repository.NotificationRepository;
import com.apimonitor.websocket.NotificationWebSocketHandler;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.LocalDateTime;

/**
 * Service for creating, reading, and managing notifications.
 * Also integrates with the WebSocket handler for real-time push delivery.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final NotificationWebSocketHandler webSocketHandler;

    /**
     * Create a notification and broadcast it via WebSocket.
     * Called by the MonitoringService on state transitions.
     */
    public Mono<Void> createAndBroadcast(Long userId, String message) {
        Notification notification = Notification.builder()
                .userId(userId)
                .message(message)
                .read(false)
                .createdAt(LocalDateTime.now())
                .build();

        return notificationRepository.save(notification)
                .doOnNext(saved -> {
                    log.info("Notification saved for user {}: {}", userId, message);
                    webSocketHandler.sendToUser(userId, toResponse(saved));
                })
                .then();
    }

    /**
     * Get all notifications for a user.
     */
    public Flux<NotificationResponse> getUserNotifications(Long userId) {
        return notificationRepository.findByUserIdOrderByCreatedAtDesc(userId)
                .map(this::toResponse);
    }

    /**
     * Get unread notifications for a user.
     */
    public Flux<NotificationResponse> getUnreadNotifications(Long userId) {
        return notificationRepository.findByUserIdAndReadFalseOrderByCreatedAtDesc(userId)
                .map(this::toResponse);
    }

    /**
     * Get count of unread notifications.
     */
    public Mono<Long> getUnreadCount(Long userId) {
        return notificationRepository.countByUserIdAndReadFalse(userId);
    }

    /**
     * Mark a single notification as read.
     */
    public Mono<NotificationResponse> markAsRead(Long notificationId, Long userId) {
        return notificationRepository.findById(notificationId)
                .filter(n -> n.getUserId().equals(userId))
                .flatMap(notification -> {
                    notification.setRead(true);
                    return notificationRepository.save(notification);
                })
                .map(this::toResponse);
    }

    /**
     * Mark all notifications as read for a user.
     */
    public Mono<Long> markAllAsRead(Long userId) {
        return notificationRepository.markAllAsReadByUserId(userId);
    }

    /**
     * Convert entity to response DTO.
     */
    private NotificationResponse toResponse(Notification notification) {
        return NotificationResponse.builder()
                .id(notification.getId())
                .message(notification.getMessage())
                .read(notification.getRead())
                .createdAt(notification.getCreatedAt())
                .build();
    }
}
