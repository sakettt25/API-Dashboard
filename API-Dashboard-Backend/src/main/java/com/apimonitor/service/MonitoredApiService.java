package com.apimonitor.service;

import com.apimonitor.dto.ApiResponse;
import com.apimonitor.dto.ApiStatusResponse;
import com.apimonitor.dto.CreateApiRequest;
import com.apimonitor.dto.UpdateApiRequest;
import com.apimonitor.entity.MonitoredApi;
import com.apimonitor.exception.ApiNotFoundException;
import com.apimonitor.mapper.MonitoredApiMapper;
import com.apimonitor.repository.ApiCheckHistoryRepository;
import com.apimonitor.repository.MonitoredApiRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.LocalDateTime;

/**
 * Service layer for MonitoredApi CRUD operations.
 * All methods are user-scoped (only the owner can access their APIs).
 * Automatically syncs JobRunr recurring jobs when APIs are created/updated/deleted.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MonitoredApiService {

    private final MonitoredApiRepository apiRepository;
    private final ApiCheckHistoryRepository historyRepository;
    private final MonitoredApiMapper mapper;
    private final JobService jobService;

    /**
     * Create a new monitored API and schedule its recurring job.
     */
    public Mono<ApiResponse> createApi(CreateApiRequest request, Long userId) {
        MonitoredApi api = mapper.toEntity(request, userId);

        return apiRepository.save(api)
                .doOnNext(saved -> {
                    log.info("Created API monitor: {} (id={})", saved.getName(), saved.getId());
                    jobService.scheduleOrUpdateJob(saved);
                })
                .map(mapper::toResponse);
    }

    /**
     * Get all monitored APIs for the authenticated user.
     */
    public Flux<ApiResponse> getUserApis(Long userId) {
        return apiRepository.findByUserId(userId)
                .map(mapper::toResponse);
    }

    /**
     * Get a specific API by ID (with ownership check).
     */
    public Mono<ApiResponse> getApiById(Long apiId, Long userId) {
        return apiRepository.findByIdAndUserId(apiId, userId)
                .switchIfEmpty(Mono.error(new ApiNotFoundException("API not found with id: " + apiId)))
                .map(mapper::toResponse);
    }

    /**
     * Get API status including uptime percentage (computed on-the-fly from history).
     */
    public Mono<ApiStatusResponse> getApiStatus(Long apiId, Long userId) {
        return apiRepository.findByIdAndUserId(apiId, userId)
                .switchIfEmpty(Mono.error(new ApiNotFoundException("API not found with id: " + apiId)))
                .flatMap(api -> {
                    Mono<Long> totalChecks = historyRepository.countByApiId(apiId);
                    Mono<Long> successChecks = historyRepository.countByApiIdAndSuccessTrue(apiId);
                    Mono<Long> avgResponseTime = historyRepository.findAverageResponseTimeByApiId(apiId)
                            .defaultIfEmpty(0L);

                    return Mono.zip(totalChecks, successChecks, avgResponseTime)
                            .map(tuple -> {
                                long total = tuple.getT1();
                                long success = tuple.getT2();
                                long avgTime = tuple.getT3();
                                double uptime = total > 0
                                        ? (double) success / total * 100.0
                                        : 0.0;

                                return ApiStatusResponse.builder()
                                        .id(api.getId())
                                        .name(api.getName())
                                        .url(api.getUrl())
                                        .currentStatus(api.getCurrentStatus())
                                        .active(api.getActive())
                                        .uptimePercentage(Math.round(uptime * 100.0) / 100.0)
                                        .totalChecks(total)
                                        .successfulChecks(success)
                                        .averageResponseTime(avgTime)
                                        .build();
                            });
                });
    }

    /**
     * Update an existing API and re-sync its recurring job.
     */
    public Mono<ApiResponse> updateApi(Long apiId, UpdateApiRequest request, Long userId) {
        return apiRepository.findByIdAndUserId(apiId, userId)
                .switchIfEmpty(Mono.error(new ApiNotFoundException("API not found with id: " + apiId)))
                .flatMap(existing -> {
                    // Apply partial updates — only update provided (non-null) fields
                    if (request.getName() != null) existing.setName(request.getName());
                    if (request.getUrl() != null) existing.setUrl(request.getUrl());
                    if (request.getMethod() != null) existing.setMethod(request.getMethod());
                    if (request.getExpectedStatus() != null) existing.setExpectedStatus(request.getExpectedStatus());
                    if (request.getTimeoutSeconds() != null) existing.setTimeoutSeconds(request.getTimeoutSeconds());
                    if (request.getIntervalMinutes() != null) existing.setIntervalMinutes(request.getIntervalMinutes());
                    if (request.getActive() != null) existing.setActive(request.getActive());
                    existing.setUpdatedAt(LocalDateTime.now());

                    return apiRepository.save(existing);
                })
                .doOnNext(updated -> {
                    log.info("Updated API monitor: {} (id={})", updated.getName(), updated.getId());
                    if (updated.getActive()) {
                        jobService.scheduleOrUpdateJob(updated);
                    } else {
                        jobService.deleteJob(updated.getId());
                    }
                })
                .map(mapper::toResponse);
    }

    /**
     * Toggle the active status of an API.
     */
    public Mono<ApiResponse> toggleActive(Long apiId, Long userId) {
        return apiRepository.findByIdAndUserId(apiId, userId)
                .switchIfEmpty(Mono.error(new ApiNotFoundException("API not found with id: " + apiId)))
                .flatMap(api -> {
                    api.setActive(!api.getActive());
                    api.setUpdatedAt(LocalDateTime.now());
                    return apiRepository.save(api);
                })
                .doOnNext(toggled -> {
                    log.info("Toggled API {} to active={}", toggled.getName(), toggled.getActive());
                    if (toggled.getActive()) {
                        jobService.scheduleOrUpdateJob(toggled);
                    } else {
                        jobService.deleteJob(toggled.getId());
                    }
                })
                .map(mapper::toResponse);
    }

    /**
     * Delete a monitored API and remove its recurring job.
     */
    public Mono<Void> deleteApi(Long apiId, Long userId) {
        return apiRepository.findByIdAndUserId(apiId, userId)
                .switchIfEmpty(Mono.error(new ApiNotFoundException("API not found with id: " + apiId)))
                .flatMap(api -> {
                    jobService.deleteJob(api.getId());
                    log.info("Deleted API monitor: {} (id={})", api.getName(), api.getId());
                    return apiRepository.delete(api);
                });
    }
}
