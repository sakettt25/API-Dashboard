package com.apimonitor.repository;

import com.apimonitor.entity.MonitoredApi;
import org.springframework.data.repository.reactive.ReactiveCrudRepository;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/**
 * Reactive repository for MonitoredApi entity.
 */
@Repository
public interface MonitoredApiRepository extends ReactiveCrudRepository<MonitoredApi, Long> {

    Flux<MonitoredApi> findByUserId(Long userId);

    Mono<MonitoredApi> findByIdAndUserId(Long id, Long userId);

    Flux<MonitoredApi> findByActiveTrue();

    Mono<Void> deleteByIdAndUserId(Long id, Long userId);
}
