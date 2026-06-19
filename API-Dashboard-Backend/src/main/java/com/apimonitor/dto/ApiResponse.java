package com.apimonitor.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * DTO returned when listing or viewing monitored APIs.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ApiResponse {

    private Long id;
    private String name;
    private String url;
    private String method;
    private Integer expectedStatus;
    private Integer timeoutSeconds;
    private Integer intervalMinutes;
    private Boolean active;
    private String currentStatus;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
