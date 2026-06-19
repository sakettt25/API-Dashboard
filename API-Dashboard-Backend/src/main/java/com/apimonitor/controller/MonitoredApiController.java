package com.apimonitor.controller;

import com.apimonitor.dto.ApiResponse;
import com.apimonitor.dto.ApiStatusResponse;
import com.apimonitor.dto.CreateApiRequest;
import com.apimonitor.dto.UpdateApiRequest;
import com.apimonitor.service.MonitoredApiService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/**
 * REST controller for managing monitored APIs.
 * All endpoints require JWT authentication.
 * The userId is extracted from the JWT token (stored in Authentication credentials).
 */
@RestController
@RequestMapping("/api/monitors")
@RequiredArgsConstructor
public class MonitoredApiController {

    private final MonitoredApiService apiService;

    /**
     * POST /api/monitors — Create a new monitored API.
     */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Mono<ApiResponse> createApi(@Valid @RequestBody CreateApiRequest request,
                                       Authentication auth) {
        Long userId = extractUserId(auth);
        return apiService.createApi(request, userId);
    }

    /**
     * GET /api/monitors — List all APIs for the authenticated user.
     */
    @GetMapping
    public Flux<ApiResponse> getUserApis(Authentication auth) {
        Long userId = extractUserId(auth);
        return apiService.getUserApis(userId);
    }

    /**
     * GET /api/monitors/{id} — Get a specific API by ID.
     */
    @GetMapping("/{id}")
    public Mono<ApiResponse> getApiById(@PathVariable Long id, Authentication auth) {
        Long userId = extractUserId(auth);
        return apiService.getApiById(id, userId);
    }

    /**
     * GET /api/monitors/{id}/status — Get API status with uptime percentage.
     */
    @GetMapping("/{id}/status")
    public Mono<ApiStatusResponse> getApiStatus(@PathVariable Long id, Authentication auth) {
        Long userId = extractUserId(auth);
        return apiService.getApiStatus(id, userId);
    }

    /**
     * PUT /api/monitors/{id} — Update a monitored API.
     */
    @PutMapping("/{id}")
    public Mono<ApiResponse> updateApi(@PathVariable Long id,
                                       @Valid @RequestBody UpdateApiRequest request,
                                       Authentication auth) {
        Long userId = extractUserId(auth);
        return apiService.updateApi(id, request, userId);
    }

    /**
     * PATCH /api/monitors/{id}/toggle — Toggle active/inactive.
     */
    @PatchMapping("/{id}/toggle")
    public Mono<ApiResponse> toggleActive(@PathVariable Long id, Authentication auth) {
        Long userId = extractUserId(auth);
        return apiService.toggleActive(id, userId);
    }

    /**
     * DELETE /api/monitors/{id} — Delete a monitored API.
     */
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public Mono<Void> deleteApi(@PathVariable Long id, Authentication auth) {
        Long userId = extractUserId(auth);
        return apiService.deleteApi(id, userId);
    }

    /**
     * Extract the userId from the Authentication object.
     * In our JWT filter, we store the userId as the "credentials" field.
     */
    private Long extractUserId(Authentication auth) {
        return (Long) auth.getCredentials();
    }
}
