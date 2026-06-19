package com.apimonitor.repository;

import com.apimonitor.entity.ApiCheckHistory;
import org.springframework.data.r2dbc.repository.Query;
import org.springframework.data.repository.reactive.ReactiveCrudRepository;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/**
 * Reactive repository for ApiCheckHistory.
 * Provides methods for querying check history and computing aggregates.
 */
@Repository
public interface ApiCheckHistoryRepository extends ReactiveCrudRepository<ApiCheckHistory, Long> {

    Flux<ApiCheckHistory> findByApiIdOrderByCheckedAtDesc(Long apiId);

    @Query("SELECT * FROM api_check_history WHERE api_id = :apiId ORDER BY checked_at DESC LIMIT :limit")
    Flux<ApiCheckHistory> findRecentByApiId(Long apiId, int limit);

    Mono<Long> countByApiId(Long apiId);

    Mono<Long> countByApiIdAndSuccessTrue(Long apiId);

    @Query("SELECT COALESCE(AVG(response_time), 0) FROM api_check_history WHERE api_id = :apiId AND success = true")
    Mono<Long> findAverageResponseTimeByApiId(Long apiId);
}
