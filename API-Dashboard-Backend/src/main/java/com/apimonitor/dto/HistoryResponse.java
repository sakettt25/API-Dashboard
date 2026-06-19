package com.apimonitor.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * DTO for API check history records.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class HistoryResponse {

    private Long id;
    private Long apiId;
    private Integer statusCode;
    private Long responseTime;
    private Boolean success;
    private String errorMessage;
    private LocalDateTime checkedAt;
}
