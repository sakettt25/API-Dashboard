package com.apimonitor.mapper;

import com.apimonitor.dto.ApiResponse;
import com.apimonitor.dto.CreateApiRequest;
import com.apimonitor.entity.MonitoredApi;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

/**
 * Mapper between MonitoredApi entity and DTOs.
 * Keeps conversion logic out of the service layer.
 */
@Component
public class MonitoredApiMapper {

    /**
     * Convert a CreateApiRequest DTO to a MonitoredApi entity.
     */
    public MonitoredApi toEntity(CreateApiRequest request, Long userId) {
        LocalDateTime now = LocalDateTime.now();
        return MonitoredApi.builder()
                .userId(userId)
                .name(request.getName())
                .url(request.getUrl())
                .method(request.getMethod())
                .expectedStatus(request.getExpectedStatus())
                .timeoutSeconds(request.getTimeoutSeconds())
                .intervalMinutes(request.getIntervalMinutes())
                .active(true)
                .currentStatus("UNKNOWN")
                .createdAt(now)
                .updatedAt(now)
                .build();
    }

    /**
     * Convert a MonitoredApi entity to an ApiResponse DTO.
     */
    public ApiResponse toResponse(MonitoredApi api) {
        return ApiResponse.builder()
                .id(api.getId())
                .name(api.getName())
                .url(api.getUrl())
                .method(api.getMethod())
                .expectedStatus(api.getExpectedStatus())
                .timeoutSeconds(api.getTimeoutSeconds())
                .intervalMinutes(api.getIntervalMinutes())
                .active(api.getActive())
                .currentStatus(api.getCurrentStatus())
                .createdAt(api.getCreatedAt())
                .updatedAt(api.getUpdatedAt())
                .build();
    }
}
