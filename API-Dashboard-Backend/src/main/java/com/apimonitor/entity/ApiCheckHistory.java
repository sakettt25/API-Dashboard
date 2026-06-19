package com.apimonitor.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Column;
import org.springframework.data.relational.core.mapping.Table;

import java.time.LocalDateTime;

/**
 * Entity representing a single API health check result.
 * Each check records the status code, response time, and success/failure.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Table("api_check_history")
public class ApiCheckHistory {

    @Id
    private Long id;

    @Column("api_id")
    private Long apiId;

    @Column("status_code")
    private Integer statusCode;

    @Column("response_time")
    private Long responseTime;

    private Boolean success;

    @Column("error_message")
    private String errorMessage;

    @Column("checked_at")
    private LocalDateTime checkedAt;
}
