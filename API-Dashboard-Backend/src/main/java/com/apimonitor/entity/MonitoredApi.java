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
 * Entity representing an API/website being monitored.
 * Each record belongs to a user and has its own monitoring schedule.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Table("monitored_apis")
public class MonitoredApi {

    @Id
    private Long id;

    @Column("user_id")
    private Long userId;

    private String name;

    private String url;

    @Builder.Default
    private String method = "GET";

    @Column("expected_status")
    @Builder.Default
    private Integer expectedStatus = 200;

    @Column("timeout_seconds")
    @Builder.Default
    private Integer timeoutSeconds = 5;

    @Column("interval_minutes")
    @Builder.Default
    private Integer intervalMinutes = 5;

    @Builder.Default
    private Boolean active = true;

    @Column("current_status")
    @Builder.Default
    private String currentStatus = "UNKNOWN";

    @Column("created_at")
    private LocalDateTime createdAt;

    @Column("updated_at")
    private LocalDateTime updatedAt;
}
