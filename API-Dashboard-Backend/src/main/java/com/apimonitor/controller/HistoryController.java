package com.apimonitor.controller;

import com.apimonitor.dto.HistoryResponse;
import com.apimonitor.exception.ApiNotFoundException;
import com.apimonitor.repository.ApiCheckHistoryRepository;
import com.apimonitor.repository.MonitoredApiRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/**
 * REST controller for viewing API check history.
 * Results are scoped to the authenticated user's APIs.
 */
@RestController
@RequestMapping("/api/history")
@RequiredArgsConstructor
public class HistoryController {

    private final ApiCheckHistoryRepository historyRepository;
    private final MonitoredApiRepository apiRepository;

    /**
     * GET /api/history/{apiId} — Get all check history for an API.
     */
    @GetMapping("/{apiId}")
    public Flux<HistoryResponse> getHistory(@PathVariable Long apiId,
                                            Authentication auth) {
        Long userId = (Long) auth.getCredentials();

        return apiRepository.findByIdAndUserId(apiId, userId)
                .switchIfEmpty(Mono.error(
                        new ApiNotFoundException("API not found with id: " + apiId)))
                .flatMapMany(api -> historyRepository.findByApiIdOrderByCheckedAtDesc(apiId))
                .map(h -> HistoryResponse.builder()
                        .id(h.getId())
                        .apiId(h.getApiId())
                        .statusCode(h.getStatusCode())
                        .responseTime(h.getResponseTime())
                        .success(h.getSuccess())
                        .errorMessage(h.getErrorMessage())
                        .checkedAt(h.getCheckedAt())
                        .build()
                );
    }

    /**
     * GET /api/history/{apiId}/recent?limit=20 — Get recent checks.
     */
    @GetMapping("/{apiId}/recent")
    public Flux<HistoryResponse> getRecentHistory(@PathVariable Long apiId,
                                                   @RequestParam(defaultValue = "20") int limit,
                                                   Authentication auth) {
        Long userId = (Long) auth.getCredentials();

        return apiRepository.findByIdAndUserId(apiId, userId)
                .switchIfEmpty(Mono.error(
                        new ApiNotFoundException("API not found with id: " + apiId)))
                .flatMapMany(api -> historyRepository.findRecentByApiId(apiId, limit))
                .map(h -> HistoryResponse.builder()
                        .id(h.getId())
                        .apiId(h.getApiId())
                        .statusCode(h.getStatusCode())
                        .responseTime(h.getResponseTime())
                        .success(h.getSuccess())
                        .errorMessage(h.getErrorMessage())
                        .checkedAt(h.getCheckedAt())
                        .build()
                );
    }
}
