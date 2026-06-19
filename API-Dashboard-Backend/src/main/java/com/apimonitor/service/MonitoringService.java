package com.apimonitor.service;

import com.apimonitor.entity.ApiCheckHistory;
import com.apimonitor.entity.MonitoredApi;
import com.apimonitor.repository.ApiCheckHistoryRepository;
import com.apimonitor.repository.MonitoredApiRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

import java.time.LocalDateTime;

/**
 * Core monitoring service that orchestrates a single health check:
 * 1. Load the API config from DB
 * 2. Call the API via WebClient
 * 3. Determine success based on expected status code
 * 4. Save the check result to history
 * 5. Detect state transitions (UP→DOWN, DOWN→UP) and notify
 *
 * This service is called by JobRunr recurring jobs.
 * Note: Because JobRunr runs on its own thread pool, we use .block() here
 * — this is the ONE accepted place for blocking, isolated from the Netty event loop.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MonitoringService {

    private final MonitoredApiRepository apiRepository;
    private final ApiCheckHistoryRepository historyRepository;
    private final WebClientService webClientService;
    private final NotificationService notificationService;

    /**
     * Execute a health check for the given API ID.
     * Called by JobRunr recurring jobs — runs on JobRunr's background thread pool.
     * We use .block() here because JobRunr requires synchronous execution.
     */
    public void executeCheck(Long apiId) {
        log.debug("Executing health check for API id={}", apiId);

        // This .block() is intentional — JobRunr runs jobs on its own thread pool,
        // NOT on the Netty event loop. This is the single accepted blocking point.
        executeCheckReactive(apiId).block();
    }

    /**
     * Reactive implementation of the health check pipeline.
     */
    public Mono<Void> executeCheckReactive(Long apiId) {
        return apiRepository.findById(apiId)
                .filter(MonitoredApi::getActive)
                .flatMap(api -> webClientService.callApi(api.getUrl(), api.getMethod(), api.getTimeoutSeconds())
                        .flatMap(result -> {
                            boolean isSuccess = result.success()
                                    && result.statusCode() == api.getExpectedStatus();

                            String newStatus = isSuccess ? "UP" : "DOWN";
                            String previousStatus = api.getCurrentStatus();

                            ApiCheckHistory history = ApiCheckHistory.builder()
                                    .apiId(api.getId())
                                    .statusCode(result.statusCode())
                                    .responseTime(result.responseTimeMs())
                                    .success(isSuccess)
                                    .errorMessage(result.errorMessage())
                                    .checkedAt(LocalDateTime.now())
                                    .build();

                            return historyRepository.save(history)
                                    .then(updateStatusAndNotify(api, previousStatus, newStatus));
                        })
                )
                .then();
    }

    /**
     * Update the API's current status and send a notification if the state changed.
     */
    private Mono<Void> updateStatusAndNotify(MonitoredApi api, String previousStatus, String newStatus) {
        api.setCurrentStatus(newStatus);
        api.setUpdatedAt(LocalDateTime.now());

        return apiRepository.save(api)
                .flatMap(saved -> {
                    boolean stateChanged = !previousStatus.equals(newStatus)
                            && !"UNKNOWN".equals(previousStatus);

                    if (stateChanged) {
                        String message = String.format(
                                "🔔 API \"%s\" changed status: %s → %s (%s)",
                                api.getName(), previousStatus, newStatus, api.getUrl()
                        );
                        log.info(message);
                        return notificationService.createAndBroadcast(api.getUserId(), message);
                    }

                    return Mono.empty();
                })
                .then();
    }
}
