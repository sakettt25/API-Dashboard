package com.apimonitor.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * DTO for API status with uptime information.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ApiStatusResponse {

    private Long id;
    private String name;
    private String url;
    private String currentStatus;
    private Boolean active;
    private Double uptimePercentage;
    private Long totalChecks;
    private Long successfulChecks;
    private Long averageResponseTime;
}
