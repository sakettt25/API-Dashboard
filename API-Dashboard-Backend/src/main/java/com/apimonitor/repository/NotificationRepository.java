package com.apimonitor.repository;

import com.apimonitor.entity.Notification;
import org.springframework.data.r2dbc.repository.Modifying;
import org.springframework.data.r2dbc.repository.Query;
import org.springframework.data.repository.reactive.ReactiveCrudRepository;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/**
 * Reactive repository for Notification entity.
 */
@Repository
public interface NotificationRepository extends ReactiveCrudRepository<Notification, Long> {

    Flux<Notification> findByUserIdOrderByCreatedAtDesc(Long userId);

    Flux<Notification> findByUserIdAndReadFalseOrderByCreatedAtDesc(Long userId);

    Mono<Long> countByUserIdAndReadFalse(Long userId);

    @Modifying
    @Query("UPDATE notifications SET read = true WHERE user_id = :userId AND read = false")
    Mono<Long> markAllAsReadByUserId(Long userId);
}
