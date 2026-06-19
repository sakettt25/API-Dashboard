package com.apimonitor.controller;

import com.apimonitor.dto.NotificationResponse;
import com.apimonitor.service.NotificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.Map;

/**
 * REST controller for notification management.
 * All endpoints are scoped to the authenticated user.
 */
@RestController
@RequestMapping("/api/notifications")
@RequiredArgsConstructor
public class NotificationController {

    private final NotificationService notificationService;

    /**
     * GET /api/notifications — Get all notifications.
     */
    @GetMapping
    public Flux<NotificationResponse> getAllNotifications(Authentication auth) {
        Long userId = (Long) auth.getCredentials();
        return notificationService.getUserNotifications(userId);
    }

    /**
     * GET /api/notifications/unread — Get unread notifications only.
     */
    @GetMapping("/unread")
    public Flux<NotificationResponse> getUnreadNotifications(Authentication auth) {
        Long userId = (Long) auth.getCredentials();
        return notificationService.getUnreadNotifications(userId);
    }

    /**
     * GET /api/notifications/unread/count — Get count of unread notifications.
     */
    @GetMapping("/unread/count")
    public Mono<Map<String, Long>> getUnreadCount(Authentication auth) {
        Long userId = (Long) auth.getCredentials();
        return notificationService.getUnreadCount(userId)
                .map(count -> Map.of("count", count));
    }

    /**
     * PATCH /api/notifications/{id}/read — Mark a single notification as read.
     */
    @PatchMapping("/{id}/read")
    public Mono<NotificationResponse> markAsRead(@PathVariable Long id, Authentication auth) {
        Long userId = (Long) auth.getCredentials();
        return notificationService.markAsRead(id, userId);
    }

    /**
     * PATCH /api/notifications/read-all — Mark all notifications as read.
     */
    @PatchMapping("/read-all")
    public Mono<Map<String, Long>> markAllAsRead(Authentication auth) {
        Long userId = (Long) auth.getCredentials();
        return notificationService.markAllAsRead(userId)
                .map(count -> Map.of("updatedCount", count));
    }
}
